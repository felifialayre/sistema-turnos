package ar.uba.fi.ingsoft1.product_example.appointment.payment;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentMethod;
import ar.uba.fi.ingsoft1.product_example.appointment.event.TransferReceiptUploadedEvent;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;

@Service
@RequiredArgsConstructor
public class TransferReceiptService {

    private final AppointmentRepository appointmentRepository;
    private final CurrentUserResolver currentUserResolver;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.upload.dir:uploads/receipts}")
    private String uploadDir;

    private static final long MAX_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB
    private static final java.util.Set<String> ALLOWED_TYPES = java.util.Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf"
    );

    @Transactional
    public void uploadReceipt(Long appointmentId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Archivo vacío.");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo supera el límite de 10 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tipo de archivo no permitido. Usá JPG, PNG, WEBP o PDF.");
        }

        Appointment a = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno no encontrado."));

        if (a.getPaymentMethod() != PaymentMethod.TRANSFER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno no es de transferencia.");
        }

        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath();
            Files.createDirectories(dir);

            String ext = getExtension(file.getOriginalFilename(), contentType);
            String filename = "receipt_" + appointmentId + "_" + UUID.randomUUID() + ext;
            Path dest = dir.resolve(filename);

            // Borrar archivo anterior si existe
            if (a.getTransferReceiptPath() != null) {
                try { Files.deleteIfExists(Paths.get(a.getTransferReceiptPath())); } catch (Exception ignored) {}
            }

            file.transferTo(dest);
            a.setTransferReceiptPath(dest.toString());
            appointmentRepository.save(a);
            eventPublisher.publishEvent(new TransferReceiptUploadedEvent(appointmentId));

        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error al guardar el comprobante: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public Resource downloadReceipt(Long appointmentId) {
        User provider = currentUserResolver.getCurrentUser();

        Appointment a = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno no encontrado."));

        if (!a.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (a.getTransferReceiptPath() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay comprobante adjunto.");
        }

        try {
            Path path = Paths.get(a.getTransferReceiptPath());
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no encontrado en disco.");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al leer el archivo.");
        }
    }

    @Transactional(readOnly = true)
    public boolean hasReceipt(Long appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .map(a -> a.getTransferReceiptPath() != null)
                .orElse(false);
    }

    private String getExtension(String originalFilename, String contentType) {
        if (originalFilename != null && originalFilename.contains(".")) {
            return originalFilename.substring(originalFilename.lastIndexOf('.'));
        }
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png"  -> ".png";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            default -> ".bin";
        };
    }
}
