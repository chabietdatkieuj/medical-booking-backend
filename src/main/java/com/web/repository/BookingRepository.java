package com.web.repository;

import com.web.entity.Booking;
import com.web.enums.PayStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.transaction.Transactional;
import java.sql.Date;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("select b from Booking b where b.doctor.id = ?1")
    Page<Booking> findByDoctor(Long id, Pageable pageable);

    @Query(
            value = "SELECT b.* FROM booking b " +
                    "INNER JOIN doctors d ON d.id = b.doctor_id " +
                    "INNER JOIN specialty s ON s.id = d.specialty_id " +
                    "WHERE DATE(b.created_date) BETWEEN :start AND :end " +
                    "AND (b.full_name LIKE :search OR b.phone LIKE :search OR b.address LIKE :search OR d.full_name LIKE :search) " +
                    "AND (:isFilterSpecialty = false OR s.id IN (:specialtyIds))",
            countQuery = "SELECT COUNT(*) FROM booking b " +
                    "INNER JOIN doctors d ON d.id = b.doctor_id " +
                    "INNER JOIN specialty s ON s.id = d.specialty_id " +
                    "WHERE DATE(b.created_date) BETWEEN :start AND :end " +
                    "AND (b.full_name LIKE :search OR b.phone LIKE :search OR b.address LIKE :search OR d.full_name LIKE :search) " +
                    "AND (:isFilterSpecialty = false OR s.id IN (:specialtyIds))",
            nativeQuery = true
    )
    Page<Booking> findByDateAndSpecialty(
            @Param("start") Date start,
            @Param("end") Date end,
            @Param("search") String search,
            @Param("specialtyIds") List<Long> specialtyIds,
            @Param("isFilterSpecialty") boolean isFilterSpecialty,
            Pageable pageable
    );

    @Query(
            value = "SELECT b.* FROM booking b " +
                    "INNER JOIN doctors d ON d.id = b.doctor_id " +
                    "INNER JOIN specialty s ON s.id = d.specialty_id " +
                    "WHERE DATE(b.created_date) BETWEEN :start AND :end " +
                    "AND (b.full_name LIKE :search OR b.phone LIKE :search OR b.address LIKE :search OR d.full_name LIKE :search) " +
                    "AND b.pay_status = :payStatus " +
                    "AND (:isFilterSpecialty = false OR s.id IN (:specialtyIds))",
            countQuery = "SELECT COUNT(*) FROM booking b " +
                    "INNER JOIN doctors d ON d.id = b.doctor_id " +
                    "INNER JOIN specialty s ON s.id = d.specialty_id " +
                    "WHERE DATE(b.created_date) BETWEEN :start AND :end " +
                    "AND (b.full_name LIKE :search OR b.phone LIKE :search OR b.address LIKE :search OR d.full_name LIKE :search) " +
                    "AND b.pay_status = :payStatus " +
                    "AND (:isFilterSpecialty = false OR s.id IN (:specialtyIds))",
            nativeQuery = true
    )
    Page<Booking> findByDateAndSpecialtyAndPayStatus(
            @Param("start") Date start,
            @Param("end") Date end,
            @Param("search") String search,
            @Param("payStatus") String payStatus,
            @Param("specialtyIds") List<Long> specialtyIds,
            @Param("isFilterSpecialty") boolean isFilterSpecialty,
            Pageable pageable
    );


    @Query("select b from Booking b where b.user.id = ?1 ")
    Page<Booking> findByUser(Long id, Pageable pageable);

    @Query(value = "select b.* from booking b where b.user_id = ?1 and Date(b.appointment_date) between ?2 and ?3", nativeQuery = true)
    Page<Booking> findByUserAndDate(Long id, Date from, Date to, Pageable pageable);

    @Query(value = "select b.* from booking b where b.doctor_id = ?1 and Date(b.appointment_date) between ?2 and ?3", nativeQuery = true)
    Page<Booking> findByDoctor(Long id, Date start, Date end, Pageable pageable);

    @Query("select b from Booking b where b.appointmentDate = ?1")
    List<Booking> findAllByBookingDate(Date date);

    int countByAppointmentDate(Date appointmentDate);

    @Query("select b from Booking b where b.appointmentDate > current_date ")
    List<Booking> findByAppointmentDate(Date valueOf);

    @Query(value = "select sum(b.consultation_fee + b.service_fee) from booking b where " +
            "month(b.created_date) = month(CURRENT_DATE) and year(b.created_date) = year(CURRENT_DATE)", nativeQuery = true)
    Long doanhThuThangNay();

    @Query(value = "select sum(b.consultation_fee + b.service_fee) from booking b where " +
            "date(b.created_date) = CURRENT_DATE ", nativeQuery = true)
    Long doanhThuHomNay();

    @Query(value = "select sum(b.consultation_fee + b.service_fee) from booking b where " +
            "month(b.created_date) = ?1 and year(b.created_date) = ?2", nativeQuery = true)
    Long doanhThuByMonth(int month, int year);

    @Modifying
    @Transactional
    @Query("delete from Booking p where p.user.id = ?1")
    int deleteByUser(Long userId);

    @Query("SELECT b from Booking b where b.user.id = ?1")
    List<Booking> findByUserId(Long id);
}
