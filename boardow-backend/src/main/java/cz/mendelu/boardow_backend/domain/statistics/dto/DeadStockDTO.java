package cz.mendelu.boardow_backend.domain.statistics.dto;

public record DeadStockDTO(
        Long boardGameId,
        String boardGameName,
        Integer inventoryQuantity
) {
}
