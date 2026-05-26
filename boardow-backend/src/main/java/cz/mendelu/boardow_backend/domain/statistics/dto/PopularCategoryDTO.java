package cz.mendelu.boardow_backend.domain.statistics.dto;

public record PopularCategoryDTO(
        String category,
        Long count
) {
}
