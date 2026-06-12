package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockPreviewDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockResultDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockingService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.AppointmentBookingService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.AppointmentCancellationService;
import ar.uba.fi.ingsoft1.product_example.appointment.payment.AppointmentPaymentService;
import ar.uba.fi.ingsoft1.product_example.appointment.payment.AppointmentPaymentUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.payment.TransferReceiptService;
import ar.uba.fi.ingsoft1.product_example.appointment.query.AppointmentQueryService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.SlotAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@WebMvcTest(controllers = AppointmentRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class AppointmentRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppointmentCancellationService appointmentCancellationService;
    @MockitoBean
    private AppointmentQueryService appointmentQueryService;
    @MockitoBean
    private AppointmentBookingService appointmentBookingService;
    @MockitoBean
    private AppointmentPaymentService appointmentPaymentService;
    @MockitoBean
    private BlockingService blockingService;
    @MockitoBean
    private SlotAvailabilityService slotAvailabilityService;
    @MockitoBean
    private TransferReceiptService transferReceiptService;
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createAppointmentReturns201() throws Exception {
        AppointmentDTO resultDto = new AppointmentDTO(
                1L, 10L, "Corte", null, null, LocalDate.of(2025, 10, 10),
                LocalTime.of(10, 0), LocalTime.of(10, 30), "Cliente de prueba", null,
                "cliente@mail.com", null, null, true, false, null, null, false, null, null,
                null, null, null, null, null, null, null
        );

        when(appointmentBookingService.createAppointment(any(AppointmentCreateDTO.class))).thenReturn(resultDto);

        mockMvc.perform(post("/appointments")
                        .content("""
                            {
                              "catalogServiceId": 10,
                              "date": "2025-10-10",
                              "startTime": "10:00:00",
                              "clientName": "Cliente de prueba",
                              "clientEmail": "cliente@mail.com"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.clientName").value("Cliente de prueba"));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createAppointmentWithMissingFieldsReturns400() throws Exception {
        mockMvc.perform(post("/appointments")
                        .content("""
                            {
                              "startTime": "10:00:00",
                              "clientEmail": "cliente@mail.com"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.USER})
    void createAppointmentWithRegularUserIsForbidden() throws Exception {
        mockMvc.perform(post("/appointments")
                        .content("{\"catalogServiceId\": 10, \"date\": \"2025-10-10\", \"startTime\": \"10:00:00\", \"clientName\": \"Cliente\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void getByDateReturns200WithList() throws Exception {
        AppointmentDTO resultDto = new AppointmentDTO(1L, 10L, "Corte", null, null, LocalDate.of(2025, 10, 10), LocalTime.of(10, 0), LocalTime.of(10, 30), "Cliente", null, null, null, null, true, false, null, null, false, null, null, null, null, null, null, null, null, null);
        when(appointmentQueryService.getAppointmentsByDate(LocalDate.of(2025, 10, 10))).thenReturn(List.of(resultDto));

        mockMvc.perform(get("/appointments")
                        .param("date", "2025-10-10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].serviceName").value("Corte"));
    }

    @Test
    @WithMockUser
    void getByDateWithoutParamReturns400() throws Exception {
        mockMvc.perform(get("/appointments")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void getByRangeReturns200() throws Exception {
        when(appointmentQueryService.getAppointmentsByRange(LocalDate.of(2025, 10, 10), LocalDate.of(2025, 10, 15)))
                .thenReturn(List.of());

        mockMvc.perform(get("/appointments/range")
                        .param("from", "2025-10-10")
                        .param("to", "2025-10-15")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser
    void getAvailableSlotsReturns200() throws Exception {
        when(slotAvailabilityService.getAvailableSlots(eq(10L), eq(LocalDate.of(2025, 10, 10)), any()))
                .thenReturn(List.of("10:00", "10:30"));

        mockMvc.perform(get("/appointments/available-slots")
                        .param("serviceId", "10")
                        .param("date", "2025-10-10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value("10:00"));
    }

    @Test
    @WithMockUser
    void cancelAppointmentReturns200AndNotifiedStatus() throws Exception {
        when(appointmentCancellationService.cancelAppointment(1L, true)).thenReturn(true);

        mockMvc.perform(delete("/appointments/1")
                        .param("notifyClient", "true")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notified").value(true));
    }

    @Test
    @WithMockUser
    void previewBlockReturns200() throws Exception {
        BlockPreviewDTO preview = new BlockPreviewDTO(2, List.of("Client 1", "Client 2"), false);
        when(blockingService.previewBlock(LocalDate.of(2025, 10, 10), null)).thenReturn(preview);

        mockMvc.perform(get("/appointments/blocks/preview")
                        .param("date", "2025-10-10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.affectedAppointments").value(2))
                .andExpect(jsonPath("$.clientNames[0]").value("Client 1"));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createFullDayBlockReturnsCancellationSummary() throws Exception {
        when(blockingService.createBlock(any(BlockCreateDTO.class), eq(true)))
                .thenReturn(new BlockResultDTO(3, 2, 1));

        mockMvc.perform(post("/appointments/blocks")
                        .param("cancelExisting", "true")
                        .content("""
                            {
                              "date": "2025-10-10",
                              "reason": "Vacation"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelled").value(3))
                .andExpect(jsonPath("$.notified").value(2))
                .andExpect(jsonPath("$.failed").value(1));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createBlockWithoutDateReturns400() throws Exception {
        mockMvc.perform(post("/appointments/blocks")
                        .content("{\"reason\": \"Missing date\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createTimeRangeBlockReturns200() throws Exception {
        when(blockingService.createBlock(any(BlockCreateDTO.class), eq(false)))
                .thenReturn(new BlockResultDTO(0, 0, 0));

        mockMvc.perform(post("/appointments/blocks")
                        .content("""
                            {
                              "date": "2025-10-10",
                              "startTime": "13:00",
                              "endTime": "14:00",
                              "reason": "Lunch"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelled").value(0));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void deleteBlockReturns204() throws Exception {
        doNothing().when(blockingService).deleteBlock(1L);

        mockMvc.perform(delete("/appointments/blocks/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser
    void getBlocksReturns200() throws Exception {
        BlockDTO range = new BlockDTO(1L, LocalDate.of(2025, 10, 10), LocalTime.of(13, 0), LocalTime.of(14, 0), null, null, "Lunch", false);
        BlockDTO fullDay = new BlockDTO(2L, LocalDate.of(2025, 10, 11), null, null, null, null, "vacaciones", true);

        when(blockingService.getBlocksInRange(LocalDate.of(2025, 10, 10), LocalDate.of(2025, 10, 15), null))
                .thenReturn(List.of(range, fullDay));

        mockMvc.perform(get("/appointments/blocks")
                        .param("from", "2025-10-10")
                        .param("to", "2025-10-15")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].reason").value("Lunch"))
                .andExpect(jsonPath("$[1].fullDay").value(true));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getBlocksWithEmployeeIdFiltersByEmployee() throws Exception {
        when(blockingService.getBlocksInRange(any(), any(), eq(5L)))
                .thenReturn(List.of(new BlockDTO(2L, LocalDate.of(2026, 5, 25), null, null, 5L, "Ana", null, true)));

        mockMvc.perform(get("/appointments/blocks")
                        .param("from", "2026-05-01").param("to", "2026-05-30")
                        .param("employeeId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        verify(blockingService).getBlocksInRange(any(), any(), eq(5L));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getBlocksWithoutFromAndToReturns400() throws Exception {
        mockMvc.perform(get("/appointments/blocks"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.USER})
    void deleteBlockAsUserReturns403() throws Exception {
        mockMvc.perform(delete("/appointments/blocks/{id}", 1L))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.USER})
    void createBlockAsUserReturns403() throws Exception {
        mockMvc.perform(post("/appointments/blocks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new BlockCreateDTO(LocalDate.now().plusDays(1), null, null, "x", null))))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getAppointmentsWithoutDateReturns400() throws Exception {
        mockMvc.perform(get("/appointments"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void deleteNonExistentAppointmentReturns404() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
                .when(appointmentCancellationService).cancelAppointment(99L, false);

        mockMvc.perform(delete("/appointments/{id}", 99L))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void confirmTransferReturns200WithUpdatedAppointment() throws Exception {
        AppointmentDTO confirmed = new AppointmentDTO(
                7L, 10L, "Corte", null, null, LocalDate.of(2026, 6, 10),
                LocalTime.of(14, 0), LocalTime.of(14, 30), "Ana", "Gómez",
                "ana@mail.com", null, null, false, false, null, null, false, null,
                null, null, null, null, null, null, null, null
        );
        when(appointmentPaymentService.confirmTransfer(7L)).thenReturn(confirmed);

        mockMvc.perform(post("/appointments/7/confirm-transfer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.clientName").value("Ana"));
        verify(appointmentPaymentService).confirmTransfer(7L);
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void confirmTransferOnAnotherProvidersAppointmentReturns403() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN))
                .when(appointmentPaymentService).confirmTransfer(7L);

        mockMvc.perform(post("/appointments/7/confirm-transfer"))
                .andExpect(status().isForbidden());
    }

    @Test
    void confirmTransferUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(post("/appointments/7/confirm-transfer"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectTransferReturns200AndForwardsReason() throws Exception {
        AppointmentDTO rejected = new AppointmentDTO(
                7L, 10L, "Corte", null, null, LocalDate.of(2026, 6, 10),
                LocalTime.of(14, 0), LocalTime.of(14, 30), "Ana", "Gómez",
                "ana@mail.com", null, null, true, false, null, null, false, null,
                null, null, null, null, null, null, null, null
        );
        when(appointmentPaymentService.rejectTransfer(eq(7L), eq("no encontré el depósito")))
                .thenReturn(rejected);

        mockMvc.perform(post("/appointments/7/reject-transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"no encontré el depósito\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
        verify(appointmentPaymentService).rejectTransfer(7L, "no encontré el depósito");
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectTransferWithoutBodyForwardsNullReason() throws Exception {
        AppointmentDTO rejected = new AppointmentDTO(
                7L, 10L, "Corte", null, null, LocalDate.of(2026, 6, 10),
                LocalTime.of(14, 0), LocalTime.of(14, 30), "Ana", "Gómez",
                "ana@mail.com", null, null, true, false, null, null, false, null,
                null, null, null, null, null, null, null, null
        );
        when(appointmentPaymentService.rejectTransfer(eq(7L), isNull())).thenReturn(rejected);

        mockMvc.perform(post("/appointments/7/reject-transfer"))
                .andExpect(status().isOk());
        verify(appointmentPaymentService).rejectTransfer(7L, null);
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void updatePaymentReturns200WithUpdatedDto() throws Exception {
        AppointmentDTO updated = new AppointmentDTO(
                5L, 10L, "Corte", null, null, LocalDate.of(2026, 6, 10),
                LocalTime.of(14, 0), LocalTime.of(14, 30), "Ana", "Gómez",
                "ana@mail.com", null, null, false, false, null, null, false, null, null,
                PaymentStatus.FULL_PAID, "1500", "0", PaymentMethod.TRANSFER, null, null, null
        );
        when(appointmentPaymentService.updatePayment(eq(5L), any(AppointmentPaymentUpdateDTO.class)))
                .thenReturn(updated);

        mockMvc.perform(patch("/appointments/5/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"paymentStatus": "FULL_PAID", "amountPaid": 1500, "paymentMethod": "TRANSFER"}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("FULL_PAID"))
                .andExpect(jsonPath("$.amountPaid").value("1500"))
                .andExpect(jsonPath("$.amountRemaining").value("0"))
                .andExpect(jsonPath("$.paymentMethod").value("TRANSFER"));
    }

    @Test
    void updatePaymentUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(patch("/appointments/5/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"paymentStatus": "FULL_PAID"}
                            """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void updatePaymentOnNonExistentAppointmentReturns404() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found: 999"))
                .when(appointmentPaymentService).updatePayment(eq(999L), any(AppointmentPaymentUpdateDTO.class));

        mockMvc.perform(patch("/appointments/999/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"paymentStatus": "FULL_PAID"}
                            """))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void updatePaymentWithEmptyBodyReturns200_dtoFieldsAllNull() throws Exception {
        AppointmentDTO unchanged = new AppointmentDTO(
                5L, 10L, "Corte", null, null, LocalDate.of(2026, 6, 10),
                LocalTime.of(14, 0), LocalTime.of(14, 30), "Ana", null,
                "ana@mail.com", null, null, false, false, null, null, false, null, null,
                PaymentStatus.NONE, "0", null, null, null, null, null
        );
        when(appointmentPaymentService.updatePayment(eq(5L), any(AppointmentPaymentUpdateDTO.class)))
                .thenReturn(unchanged);

        mockMvc.perform(patch("/appointments/5/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectTransferOnNonPendingReturns409() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "El turno no está pendiente por transferencia."))
                .when(appointmentPaymentService).rejectTransfer(eq(7L), org.mockito.ArgumentMatchers.anyString());

        mockMvc.perform(post("/appointments/7/reject-transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"x\"}"))
                .andExpect(status().isConflict());
    }
}
