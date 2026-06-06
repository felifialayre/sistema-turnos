package ar.uba.fi.ingsoft1.product_example.appointment.blocking.day;

import java.time.LocalDate;

public record BlockedDayDetailDTO(
        LocalDate date,
        Long employeeId,
        String employeeName,
        String reason
) {
    public static BlockedDayDetailDTO from(BlockedDay b) {
        return new BlockedDayDetailDTO(
                b.getDate(),
                b.getEmployee() != null ? b.getEmployee().getId() : null,
                b.getEmployee() != null ? b.getEmployee().getName() : null,
                b.getReason()
        );
    }
}
