package cz.mendelu.boardow_backend.domain.statistics.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record PeriodicReportDTO(
        List<BoardGameStatsDTO> unrentedGames,
        Map<String, Long> popularCategories,
        List<BoardGameStatsDTO> periodBestsellers,
        BigDecimal totalRevenue
) {
}
