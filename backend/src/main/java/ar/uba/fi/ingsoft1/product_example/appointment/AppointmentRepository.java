package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("SELECT a FROM Appointment a WHERE a.provider = :provider AND a.date = :date AND (a.cancelled = false OR a.cancelled IS NULL)")
    List<Appointment> findByProviderAndDate(@Param("provider") User provider, @Param("date") LocalDate date);

    @Query("SELECT a FROM Appointment a WHERE a.provider = :provider AND a.date BETWEEN :from AND :to AND (a.cancelled = false OR a.cancelled IS NULL)")
    List<Appointment> findByProviderAndDateBetween(
            @Param("provider") User provider,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("SELECT a FROM Appointment a WHERE a.provider = :provider AND a.date = :date")
    List<Appointment> findAllIncludingCancelledByProviderAndDate(@Param("provider") User provider, @Param("date") LocalDate date);

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.provider = :provider
        AND a.employee = :employee
        AND (a.cancelled = false OR a.cancelled IS NULL)
        AND (
            a.date > :today
            OR (a.date = :today AND a.startTime >= :now)
        )
        ORDER BY a.date ASC, a.startTime ASC
    """)
    List<Appointment> findFutureAppointmentsForEmployee(
            @Param("provider") User provider,
            @Param("employee") Employee employee,
            @Param("today") LocalDate today,
            @Param("now") LocalTime now
    );

    List<Appointment> findByCatalogServiceAndCancelledTrue(CatalogService catalogService);

    List<Appointment> findByClientEmailOrderByDateDescStartTimeDesc(String clientEmail);

    List<Appointment> findByProvider(User provider);

    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE a.provider = :provider
        AND a.employee = :employee
        AND (a.cancelled = false OR a.cancelled IS NULL)
        AND a.date = :date
        AND a.startTime < :endTime
        AND a.endTime > :startTime
    """)
    boolean existsOverlappingEmployeeSlot(
            @Param("provider") User provider,
            @Param("employee") Employee employee,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );

    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE a.provider = :provider
        AND a.employee IS NULL
        AND (a.cancelled = false OR a.cancelled IS NULL)
        AND a.date = :date
        AND a.startTime < :endTime
        AND a.endTime > :startTime
    """)
    boolean existsOverlappingProviderSlot(
            @Param("provider") User provider,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );

    @Query("""
        SELECT COUNT(a) FROM Appointment a
        WHERE a.provider = :provider
        AND a.employee = :employee
        AND a.catalogService = :service
        AND (a.cancelled = false OR a.cancelled IS NULL)
        AND (
            a.date > :today
            OR (a.date = :today AND a.startTime >= :now)
        )
    """)
    long countFutureAppointmentsForAssignment(
        @Param("provider") User provider,
        @Param("employee") Employee employee,
        @Param("service") CatalogService service,
        @Param("today") LocalDate today,
        @Param("now") LocalTime now
    );

    @Query("SELECT a FROM Appointment a " +
           "WHERE LOWER(a.clientEmail) = LOWER(:clientEmail) " +
           "AND a.provider = :provider " +
           "AND (a.cancelled = true OR a.cancelledBy IS NOT NULL) " +
           "ORDER BY a.cancelledAt DESC NULLS LAST, a.date DESC")
    List<Appointment> findCancellationsByClientEmailAndProvider(
            @Param("clientEmail") String clientEmail,
            @Param("provider") User provider);

    @Modifying
    @Query("""
        DELETE FROM Appointment a
        WHERE a.cancelled = true
        AND (
            (a.cancelledAt IS NOT NULL AND a.cancelledAt < :cutoff)
            OR
            (a.cancelledAt IS NULL AND a.date < :cutoffDate)
        )
    """)
    int deleteCancelledOlderThan(
        @Param("cutoff") LocalDateTime cutoff,
        @Param("cutoffDate") LocalDate cutoffDate
    );

    @Modifying
    @Query("""
        DELETE FROM Appointment a
        WHERE (a.cancelled = false OR a.cancelled IS NULL)
        AND a.date < :cutoffDate
    """)
    int deleteCompletedOlderThan(@Param("cutoffDate") LocalDate cutoffDate);
}
