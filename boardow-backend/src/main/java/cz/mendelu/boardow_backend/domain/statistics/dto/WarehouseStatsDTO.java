package cz.mendelu.boardow_backend.domain.statistics.dto;

import java.math.BigDecimal;

public record WarehouseStatsDTO(
        Long totalGamesCount,
        Integer totalInventoryCapacity,
        Integer currentlyRentedCount,
        BigDecimal rentedPercentage,
        Long outOfStockCount
) {
}
