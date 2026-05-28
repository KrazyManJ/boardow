package cz.mendelu.boardow_backend.domain.inventory.dto;

import cz.mendelu.boardow_backend.domain.inventory.InventoryRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Inventory record response model")
public class InventoryRecordDTO {
    @Schema(description = "Unique inventory record identifier", example = "1")
    private Long id;

    @Schema(description = "Quantity of items available", example = "10")
    private Integer quantity;

    @Schema(description = "Currently available stock after accounting for active orders", example = "8")
    private Integer availableStock;

    @Schema(description = "Price per day per piece", example = "2.50")
    private BigDecimal pricePerPiecePerDay;

    @Schema(description = "Associated board game identifier", example = "5")
    private Long boardGameId;

    @Schema(description = "Associated board game name", example = "Catan")
    private String boardGameName;

    @Schema(description = "Comma-separated categories from board game", example = "Strategy,Card Game")
    private String category;

    public static InventoryRecordDTO fromEntity(InventoryRecord inventoryRecord) {
        if (inventoryRecord == null) {
            return null;
        }

        Long boardGameId = null;
        String boardGameName = null;
        String category = null;

        if (inventoryRecord.getBoardGame() != null) {
            boardGameId = inventoryRecord.getBoardGame().getId();
            boardGameName = inventoryRecord.getBoardGame().getDetailsName();
            category = inventoryRecord.getBoardGame().getAttributesBoardgameCategory();
        }

        return new InventoryRecordDTO(
                inventoryRecord.getId(),
                inventoryRecord.getQuantity(),
            null,
                inventoryRecord.getPricePerPiecePerDay(),
                boardGameId,
                boardGameName,
                category
        );
    }
}
