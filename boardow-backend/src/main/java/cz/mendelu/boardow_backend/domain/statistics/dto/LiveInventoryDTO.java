package cz.mendelu.boardow_backend.domain.statistics.dto;

public record LiveInventoryDTO(
        Long boardGameId,
        String boardGameName,
        Integer totalStock,
        Integer currentlyBorrowed,
        Integer availableStock
) {
}
