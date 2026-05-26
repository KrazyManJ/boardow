package cz.mendelu.boardow_backend.domain.order.dto;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class OrderItemDetailDto {
    private Long boardGameId;
    private String boardGameName;
    private Integer quantity;
    private BigDecimal pricePerPiece;
}
