package cz.mendelu.boardow_backend.domain.inventory.dto;

import cz.mendelu.boardow_backend.domain.inventory.InventoryRecord;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InventoryRecordDTO {
    private Long id;
    private Integer quantity;
    private BigDecimal pricePerPiecePerDay;
    private Long boardGameId;
    private String boardGameName;

    public static InventoryRecordDTO fromEntity(InventoryRecord inventoryRecord) {
        if (inventoryRecord == null) {
            return null;
        }

        Long boardGameId = null;
        String boardGameName = null;

        if (inventoryRecord.getBoardGame() != null) {
            boardGameId = inventoryRecord.getBoardGame().getId();
            boardGameName = inventoryRecord.getBoardGame().getDetailsName();
        }

        return new InventoryRecordDTO(
                inventoryRecord.getId(),
                inventoryRecord.getQuantity(),
                inventoryRecord.getPricePerPiecePerDay(),
                boardGameId,
                boardGameName
        );
    }
}
