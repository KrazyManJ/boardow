package cz.mendelu.boardow_backend.domain.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "Inventory record create/update payload")
public class InventoryRecordRequestDTO {

    @Schema(description = "Quantity of pieces in inventory", example = "10", required = true)
    @NotNull
    @PositiveOrZero
    @Min(0)
    private Integer quantity;

    @Schema(description = "Daily rental price per piece", example = "2.50", required = true)
    @NotNull
    @PositiveOrZero
    private java.math.BigDecimal pricePerPiecePerDay;

    @Schema(description = "Identifier of the board game for this inventory record", example = "5", required = true)
    @NotNull
    private Long boardGameId;
}
