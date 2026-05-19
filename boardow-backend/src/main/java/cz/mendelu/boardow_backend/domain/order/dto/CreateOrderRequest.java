package cz.mendelu.boardow_backend.domain.order.dto;

import java.util.List;
import lombok.Data;

@Data
public class CreateOrderRequest {
    private String returnDate; 
    private List<OrderItemDto> items;
    private String username; // optional for debug when no auth token provided
}
