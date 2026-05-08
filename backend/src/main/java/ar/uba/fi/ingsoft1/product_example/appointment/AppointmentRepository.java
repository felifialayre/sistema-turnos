package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.employee.Employee;
import ar.uba.fi.ingsoft1.product_example.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByProviderAndDate(User provider, LocalDate date);

    List<Appointment> findByProviderAndDateBetween(User provider, LocalDate from, LocalDate to);

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.provider = :provider
        AND a.employee = :employee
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

    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE a.provider = :provider
        AND a.employee = :employee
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
}
