package cz.mendelu.boardow_backend.domain.order.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class OrderDto {
    private Long id;
    private LocalDateTime date;
    private LocalDateTime returnDate;
    private String statusName;
    private String username;
    private String userDisplayName;
    private List<OrderItemDetailDto> items;
}
