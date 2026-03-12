package com.web.service;

import com.google.gson.*;
import com.web.entity.Booking;
import com.web.entity.Center;
import com.web.entity.Doctor;
import com.web.repository.*;

import org.apache.commons.math3.stat.descriptive.summary.Product;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;
import java.net.URI;
import java.net.http.*;
import java.sql.Date;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Collectors;
@Service
public class ChatService {

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private CenterRepository centerRepository;

    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";

    public String chatWithGemini(String userMessage, HttpSession session) {

        Date appointmentDate = extractDateFromText(userMessage);

        List<Doctor> doctors = doctorRepository.findAll();
        List<Center> centers = centerRepository.findAll();

        String doctorSummary = doctors.stream()
//                .limit(5)
                .map(d -> d.getFullName() + " - chuyên khoa: " + d.getSpecialty().getName()+" - giới tính: "+d.getGender()+" - chức danh: "+d.getPosition()
                +" - số năm kinh nghiệm: "+d.getExperienceYears()+" - chi phí khám: "+d.getConsultationFee())
                .collect(Collectors.joining("; "));

        String centerSummary = centers.stream()
//                .limit(5)
                .map(d -> d.getCenterName() + ", địa chỉ: " + d.getStreet()+","+d.getWard()+","+d.getDistrict()+", "+d.getCity())
                .collect(Collectors.joining("; "));

        // === 2. Số lịch đã đặt trong ngày ===
        int bookedCount = bookingRepository.countByAppointmentDate(appointmentDate);

        // === 3. Prompt SIÊU NGẮN ===
        String prompt = """
        Bạn là trợ lý đặt lịch khám.
        Trả lời ngắn gọn, rõ ràng, bằng tiếng Việt.

        Dữ liệu:
        - Ngày hỏi: %s
        - Số lịch đã đặt: %d
        - Bác sĩ: %s
        - Các cơ sở khám: %s

        Nếu khách muốn đặt lịch:
        → hỏi tên, SĐT, ngày, giờ, bác sĩ.

        Câu hỏi: %s
        """.formatted(
                appointmentDate,
                bookedCount,
                doctorSummary,
                centerSummary,
                userMessage
        );

        return callGemini(prompt);
    }

    private String callGemini(String prompt) {
        try {
            JsonObject root = new JsonObject();
            JsonArray contents = new JsonArray();
            JsonObject userMsg = new JsonObject();

            userMsg.addProperty("role", "user");
            JsonArray parts = new JsonArray();
            JsonObject text = new JsonObject();
            text.addProperty("text", prompt);
            parts.add(text);

            userMsg.add("parts", parts);
            contents.add(userMsg);
            root.add("contents", contents);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GEMINI_URL + "?key=" + geminiApiKey))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(root.toString()))
                    .build();

            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();

            return json.getAsJsonArray("candidates")
                    .get(0).getAsJsonObject()
                    .getAsJsonObject("content")
                    .getAsJsonArray("parts")
                    .get(0).getAsJsonObject()
                    .get("text").getAsString();

        } catch (Exception e) {
            return "❌ Hệ thống đang bận, vui lòng thử lại.";
        }
    }

    // === Trích ngày ===
    public Date extractDateFromText(String text) {
        text = text.toLowerCase();

        Pattern p = Pattern.compile("(\\d{1,2})[/-](\\d{1,2})");
        Matcher m = p.matcher(text);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1));
            int month = Integer.parseInt(m.group(2));
            return Date.valueOf(LocalDate.of(LocalDate.now().getYear(), month, day));
        }

        if (text.contains("hôm nay")) return Date.valueOf(LocalDate.now());
        if (text.contains("ngày mai")) return Date.valueOf(LocalDate.now().plusDays(1));

        return Date.valueOf(LocalDate.now());
    }
}
