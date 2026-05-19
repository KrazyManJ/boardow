package cz.mendelu.boardow_backend.domain.order.dto;

import lombok.Data;

@Data
public class OrderItemDto {
    private Long boardGameId;
    private Integer quantity;
}
