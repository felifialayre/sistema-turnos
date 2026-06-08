package ar.uba.fi.ingsoft1.product_example.public_booking.service;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.public_booking.dto.PublicEmployeeDTO;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@ExtendWith(MockitoExtension.class)
class PublicEmployeeServiceTest {

    @Mock private ProviderLookupService providerLookupService;
    @Mock private EmployeeRepository employeeRepository;

    @InjectMocks private PublicEmployeeService publicEmployeeService;

    private User provider;
    private CatalogService svc;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        svc = new CatalogService();
        svc.setId(10L);
    }

    private Employee employeeAssignedTo(long id, String name, CatalogService service) {
        Employee e = new Employee(name, null, "Peluquero", null, null, provider);
        e.setId(id);
        e.setActive(true);
        e.setDeleted(false);
        e.setAssignedServices(Set.of(service));
        return e;
    }

    @Test
    void getEmployeesForService_filtersByServiceAndMapsToDto() {
        CatalogService other = new CatalogService();
        other.setId(99L);
        Employee e1 = employeeAssignedTo(101L, "Ana", svc);
        Employee e2 = employeeAssignedTo(102L, "Bruno", svc);
        Employee e3 = employeeAssignedTo(103L, "Otro", other);

        when(providerLookupService.findBySlug("juan")).thenReturn(provider);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true))
                .thenReturn(List.of(e1, e2, e3));

        PageResponse<PublicEmployeeDTO> page = publicEmployeeService.getEmployeesForService("juan", 10L, 0, 10);

        assertEquals(2, page.totalElements());
        assertEquals(2, page.content().size());
        assertEquals("Ana", page.content().get(0).name());
    }

    @Test
    void getEmployeesForService_pageBeyondResults_returnsEmptyContentButKeepsTotal() {
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true))
                .thenReturn(List.of(employeeAssignedTo(101L, "Ana", svc)));

        PageResponse<PublicEmployeeDTO> page = publicEmployeeService.getEmployeesForService("juan", 10L, 1, 10);

        assertEquals(1, page.totalElements());
        assertTrue(page.content().isEmpty());
    }
}
