package ar.uba.fi.ingsoft1.product_example.notification;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@Tag(name = "7 - Notifications")
@RequiredArgsConstructor
class NotificationController {

    private final NotificationService notificationService;

    @GetMapping(produces = "application/json")
    @Operation(summary = "List notifications for the current provider")
    ResponseEntity<List<NotificationDTO>> list() {
        return ResponseEntity.ok(notificationService.listForCurrentUser());
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    ResponseEntity<Void> markAllRead() {
        notificationService.markAllRead();
        return ResponseEntity.noContent().build();
    }
}
