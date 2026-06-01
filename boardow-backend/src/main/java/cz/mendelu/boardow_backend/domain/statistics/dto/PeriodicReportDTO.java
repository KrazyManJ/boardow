package cz.mendelu.boardow_backend.domain.statistics.dto;

import java.math.BigDecimal;
import java.util.List;

public record PeriodicReportDTO(
        List<BoardGameStatsDTO> unrentedGames,
        List<CategoryStatsDTO> popularCategories,
        List<BoardGameStatsDTO> periodBestsellers,
        BigDecimal totalRevenue
) {
}

