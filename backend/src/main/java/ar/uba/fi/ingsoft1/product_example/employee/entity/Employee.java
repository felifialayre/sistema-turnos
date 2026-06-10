package ar.uba.fi.ingsoft1.product_example.employee.entity;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "employees")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Employee {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 100)
    private String lastName;

    @Column(nullable = false, length = 100)
    private String role;

    @Column(length = 120)
    private String phone;

    @Column(length = 120)
    private String email;

    @Column(nullable = false)
    private Boolean active;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private Boolean deleted = false;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private Boolean providerProfile = false;

    @ManyToMany
    @JoinTable(
            name = "employee_catalog_services",
            joinColumns = @JoinColumn(name = "employee_id"),
            inverseJoinColumns = @JoinColumn(name = "catalog_service_id")
    )
    private Set<CatalogService> assignedServices = new HashSet<>();

    @OneToMany(mappedBy = "employee", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EmployeeAvailabilityConfig> availabilityConfigs = new ArrayList<>();

    public Employee(Long id, User user, String name, String lastName, String role, String phone, String email, Boolean active) {
        this.id = id;
        this.user = user;
        this.name = name;
        this.lastName = lastName;
        this.role = role;
        this.phone = phone;
        this.email = email;
        this.active = active;
        this.deleted = false;
        this.providerProfile = false;
        this.assignedServices = new HashSet<>();
        this.availabilityConfigs = new ArrayList<>();
    }

    public Employee(String name, String lastName, String role, String phone, String email, User user) {
        this.name = name;
        this.lastName = lastName;
        this.role = role;
        this.phone = phone;
        this.email = email;
        this.user = user;
        this.active = true;
        this.deleted = false;
        this.providerProfile = false;
        this.assignedServices = new HashSet<>();
        this.availabilityConfigs = new ArrayList<>();
    }
}
