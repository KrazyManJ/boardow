package cz.mendelu.boardow_backend.domain.order;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import lombok.Data;
import lombok.NoArgsConstructor;

@Embeddable
@Data
@NoArgsConstructor
public class BoardGameOrderId implements Serializable {

    @Column(name = "board_game_id")
    private Long boardGameId;

    @Column(name = "order_id")
    private Long orderId;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        BoardGameOrderId that = (BoardGameOrderId) o;
        return Objects.equals(boardGameId, that.boardGameId)
                && Objects.equals(orderId, that.orderId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(boardGameId, orderId);
    }
}

