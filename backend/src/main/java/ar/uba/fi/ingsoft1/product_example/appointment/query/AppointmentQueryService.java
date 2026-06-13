package ar.uba.fi.ingsoft1.product_example.appointment.query;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.uba.fi.ingsoft1.product_example.shared.exception.ResourceNotFoundException;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@Service
@Transactional
public class AppointmentQueryService {

    private final AppointmentRepository appointmentRepository;
    private final CurrentUserResolver currentUserResolver;

    public AppointmentQueryService(
            AppointmentRepository appointmentRepository,
            CurrentUserResolver currentUserResolver) {
        this.appointmentRepository = appointmentRepository;
        this.currentUserResolver = currentUserResolver;
    }

    public List<AppointmentDTO> getAppointmentsByDate(LocalDate date) {
        User provider = currentUserResolver.getCurrentUser();
        return appointmentRepository.findByProviderAndDate(provider, date)
                .stream().map(AppointmentDTO::from).toList();
    }

    public List<AppointmentDTO> getAppointmentsByRange(LocalDate from, LocalDate to) {
        User provider = currentUserResolver.getCurrentUser();
        return appointmentRepository.findByProviderAndDateBetween(provider, from, to)
                .stream().map(AppointmentDTO::from).toList();
    }

    public Appointment getById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Turno no encontrado."));
    }
}
