package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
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
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE a.catalogService = :service
        AND a.date = :date
        AND a.startTime < :endTime
        AND a.endTime > :startTime
    """)
    boolean existsOverlappingSlot(
        @Param("service") CatalogService service,
        @Param("date") LocalDate date,
        @Param("startTime") LocalTime startTime,
        @Param("endTime") LocalTime endTime
    );
}
