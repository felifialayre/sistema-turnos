package ar.uba.fi.ingsoft1.product_example.public_booking.service;

import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ar.uba.fi.ingsoft1.product_example.public_booking.dto.PublicProviderDTO;

@ExtendWith(MockitoExtension.class)
class PublicProviderServiceTest {

    @Mock private ProviderLookupService providerLookupService;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private LocalScheduleService localScheduleService;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;

    private PublicProviderService publicProviderService;
    private User provider;
    private CatalogService service;

    @BeforeEach
    void setUp() {
        publicProviderService = new PublicProviderService(
                providerLookupService, catalogServiceRepository, localScheduleService, scheduleConfigRepository
        );

        provider = new User();
        provider.setId(1L);
        provider.setUsername("juan@test.com");
        provider.setNombre("Juan");

        service = new CatalogService();
        service.setId(10L);
        service.setUser(provider);
    }

    @Test
    void getActiveDays_intersectaConJornadaDelLocal() {
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        
        when(localScheduleService.getOpenDays(provider)).thenReturn(Set.of(1, 2, 3, 4, 5));

        List<ScheduleConfig> allWeek = new java.util.ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            ScheduleConfig c = new ScheduleConfig();
            c.setDayOfWeek(i);
            c.setActive(true);
            allWeek.add(c);
        }
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service)).thenReturn(allWeek);

        List<Integer> activeDays = publicProviderService.getActiveDays("juan", 10L);

        assertEquals(5, activeDays.size());
        assertTrue(activeDays.containsAll(List.of(1, 2, 3, 4, 5)));
    }

    @Test
    void getActiveDays_transformsSundayToZero() {
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        when(localScheduleService.getOpenDays(provider)).thenReturn(Set.of(1, 7));

        ScheduleConfig c1 = new ScheduleConfig(); c1.setDayOfWeek(1); c1.setActive(true);
        ScheduleConfig c2 = new ScheduleConfig(); c2.setDayOfWeek(7); c2.setActive(true);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service)).thenReturn(List.of(c1, c2));

        List<Integer> activeDays = publicProviderService.getActiveDays("juan", 10L);

        assertEquals(2, activeDays.size());
        assertTrue(activeDays.contains(1));
        assertTrue(activeDays.contains(0));
    }

    @Test
    void getActiveDays_serviceOfAnotherProvider_throws404() {
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);
        User other = new User();
        other.setId(2L);
        CatalogService foreign = new CatalogService();
        foreign.setId(10L);
        foreign.setUser(other);
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(foreign));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> publicProviderService.getActiveDays("juan", 10L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getProviderDetails_returnsFullDtoWithParsedSchedule() {
        provider.setNombreLocal("Mi Local");
        provider.setRubro("Barbería");
        provider.setDiasAtencion("1,2,3");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);

        CatalogService s = new CatalogService("Corte", 30, BigDecimal.valueOf(1000), provider);
        s.setId(10L);
        s.setActive(true);
        s.setDepositRequired(false);
        when(catalogServiceRepository.findByUserAndActive(provider, true)).thenReturn(List.of(s));
        when(localScheduleService.hasAnyHoursConfigured(provider)).thenReturn(true);

        PublicProviderDTO dto = publicProviderService.getProviderDetails("juan");

        assertEquals("Mi Local", dto.name());
        assertEquals("Barbería", dto.rubro());
        assertEquals(1, dto.activeServicesCount());
        assertEquals(List.of(1, 2, 3), dto.diasAtencion());
        assertNotNull(dto.horariosPorDia());
        assertEquals("09:00", dto.horariosPorDia().get(1).apertura());
        assertEquals("18:00", dto.horariosPorDia().get(1).cierre());
        assertTrue(dto.bookingReady());
    }

    @Test
    void getProviderDetails_fallsBackToNombreAndNullsMissingSchedule() {
        provider.setNombreLocal(null);
        provider.setNombre("Juan");
        provider.setRubro(null);
        provider.setDiasAtencion(null);
        provider.setHorariosPorDia(null);
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);
        when(catalogServiceRepository.findByUserAndActive(provider, true)).thenReturn(List.of());
        when(localScheduleService.hasAnyHoursConfigured(provider)).thenReturn(false);

        PublicProviderDTO dto = publicProviderService.getProviderDetails("juan");

        assertEquals("Juan", dto.name());
        assertEquals("Sin definir", dto.rubro());
        assertNull(dto.diasAtencion());
        assertNull(dto.horariosPorDia());
        assertEquals(0, dto.activeServicesCount());
        assertFalse(dto.bookingReady());
    }

    @Test
    void getProviderDetails_usesUsernameWhenNoNamesAndIgnoresInvalidJson() {
        provider.setNombreLocal(null);
        provider.setNombre(null);
        provider.setDiasAtencion("");
        provider.setHorariosPorDia("esto no es json {");
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);
        when(catalogServiceRepository.findByUserAndActive(provider, true)).thenReturn(List.of());
        when(localScheduleService.hasAnyHoursConfigured(provider)).thenReturn(false);

        PublicProviderDTO dto = publicProviderService.getProviderDetails("juan");

        assertEquals("juan@test.com", dto.name());
        assertNull(dto.diasAtencion());
        assertNull(dto.horariosPorDia());
    }
}