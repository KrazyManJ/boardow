package cz.mendelu.boardow_backend.domain.statistics.dto;

public record BestsellerDTO(
        Long boardGameId,
        String boardGameName,
        Integer quantity
) {
}
