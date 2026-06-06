package ar.uba.fi.ingsoft1.product_example.notification.controller;

import ar.uba.fi.ingsoft1.product_example.notification.dto.NotificationDTO;
import ar.uba.fi.ingsoft1.product_example.notification.dto.NotificationSearchDTO;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/notifications")
@Tag(name = "7 - Notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping(produces = "application/json")
    @Operation(summary = "List notifications for the current provider")
    ResponseEntity<PageResponse<NotificationDTO>> list(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false)    String sort
    ) {
        NotificationSearchDTO filter = new NotificationSearchDTO(page, size, Optional.ofNullable(sort));
        return ResponseEntity.ok(notificationService.listForCurrentUser(filter));
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    ResponseEntity<Void> markAllRead() {
        notificationService.markAllRead();
        return ResponseEntity.noContent().build();
    }
}