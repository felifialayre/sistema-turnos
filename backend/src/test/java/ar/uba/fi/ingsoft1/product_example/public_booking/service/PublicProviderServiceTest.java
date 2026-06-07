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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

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
}