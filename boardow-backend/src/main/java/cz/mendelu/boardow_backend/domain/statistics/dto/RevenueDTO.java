package cz.mendelu.boardow_backend.domain.statistics.dto;

import java.math.BigDecimal;

public record RevenueDTO(
        int year,
        int month,
        BigDecimal revenue
) {
}
