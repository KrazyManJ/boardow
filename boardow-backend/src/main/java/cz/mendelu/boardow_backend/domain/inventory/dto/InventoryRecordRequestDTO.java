package cz.mendelu.boardow_backend.domain.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InventoryRecordRequestDTO {

    @NotNull
    @PositiveOrZero
    private Integer quantity;

    @NotNull
    @PositiveOrZero
    private java.math.BigDecimal pricePerPiecePerDay;

    @NotNull
    private Long boardGameId;
}
