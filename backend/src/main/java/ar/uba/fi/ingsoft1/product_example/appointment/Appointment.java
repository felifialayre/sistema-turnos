package ar.uba.fi.ingsoft1.product_example.appointment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "appointments")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Appointment {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "catalog_service_id", nullable = true)
    private CatalogService catalogService;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id", nullable = false)
    private User provider;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Column(nullable = false, length = 100)
    private String clientName;

    @Column(length = 100)
    private String clientLastName;

    @Column(length = 100)
    private String clientEmail;

    @Column(length = 20)
    private String clientPhone;

    @Column(length = 500)
    private String internalNote;

    @Column(nullable = false)
    private Boolean createdManually;

    @Column(nullable = false, length = 20)
    private Boolean cancelled = false;

    @Column(length = 300)
    private String cancellationReason;

    @Column
    private LocalDateTime cancelledAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CancellationActor cancelledBy;

    @Column
    private Long clientTelegramChatId;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.NONE;

    @Column(precision = 12, scale = 2)
    private BigDecimal amountPaid;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PaymentMethod paymentMethod;

    @Column(length = 64)
    private String mpPaymentId;

    @Column(precision = 12, scale = 2)
    private BigDecimal refundAmount;

    @Column(length = 500)
    private String transferReceiptPath;

    public Appointment(CatalogService catalogService, User provider, Employee employee,
                       LocalDate date, LocalTime startTime, LocalTime endTime,
                       String clientName, String clientLastName, String clientEmail, String clientPhone,
                       String internalNote, Boolean createdManually) {
        this.catalogService = catalogService;
        this.provider = provider;
        this.employee = employee;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.clientName = clientName;
        this.clientLastName = clientLastName;
        this.clientEmail = clientEmail;
        this.clientPhone = clientPhone;
        this.internalNote = internalNote;
        this.createdManually = createdManually;
        this.cancelled = false;
        this.paymentStatus = PaymentStatus.NONE;
    }
}