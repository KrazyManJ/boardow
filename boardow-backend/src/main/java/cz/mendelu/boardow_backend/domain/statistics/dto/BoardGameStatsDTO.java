package cz.mendelu.boardow_backend.domain.statistics.dto;

public record BoardGameStatsDTO(
        Long id,
        String name,
        Integer rentalCount
) {
}
