package cz.mendelu.boardow_backend.domain.inventory;

import cz.mendelu.boardow_backend.domain.boardgame.BoardGame;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "inventory_records")
@Data
@NoArgsConstructor
public class InventoryRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "record_id")
    private Long id;

    @Column(name = "price_per_piece_per_day", precision = 10, scale = 2)
    @NotNull
    private BigDecimal pricePerPiecePerDay;

    @NotNull
    @Min(0)
    @Column(name = "quantity")
    private Integer quantity;

    @ManyToOne
    @NotNull
    @JoinColumn(name = "board_game_id")
    private BoardGame boardGame;
}

