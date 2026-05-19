package cz.mendelu.boardow_backend.domain.order;

import cz.mendelu.boardow_backend.domain.boardgame.BoardGame;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "board_game_orders")
@Data
@NoArgsConstructor
public class BoardGameOrder {

    @EmbeddedId
    private BoardGameOrderId id;

    @ManyToOne
    @MapsId("boardGameId")
    @JoinColumn(name = "board_game_id")
    private BoardGame boardGame;

    @ManyToOne
    @MapsId("orderId")
    @JoinColumn(name = "order_id")
    private OrderEntity order;

    @Column(name = "price_per_piece", precision = 10, scale = 2)
    private BigDecimal pricePerPiece;

    @Column(name = "quantity")
    private Integer quantity;
}

