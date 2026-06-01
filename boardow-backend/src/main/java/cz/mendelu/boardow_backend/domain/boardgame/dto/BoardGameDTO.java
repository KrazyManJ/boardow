package cz.mendelu.boardow_backend.domain.boardgame.dto;

import cz.mendelu.boardow_backend.domain.boardgame.BoardGame;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Board game response model")
public class BoardGameDTO {
    @Schema(description = "Unique identifier of the board game", example = "1")
    private Long id;

    @Schema(description = "Board game title", example = "Catan")
    private String name;

    @Schema(description = "Thumbnail URL for the board game", example = "https://example.com/catan.png")
    private String thumbnail;

    @Schema(description = "Short description of the board game", example = "Strategy game for 3-4 players")
    private String description;

    @Schema(description = "Minimum number of players", example = "3")
    private String minPlayers;

    @Schema(description = "Maximum number of players", example = "4")
    private String maxPlayers;

    @Schema(description = "Average playing time", example = "60 min")
    private String playingTime;

    @Schema(description = "Year the game was published", example = "1995")
    private String yearPublished;

    @Schema(description = "Minimum recommended age", example = "10")
    private String minAge;

    @Schema(description = "Category or categories of the game", example = "Strategy, Family")
    private String category;

    @Schema(description = "Average rating of the game", example = "8.2")
    private String averageRating;

    @Schema(description = "Inventory record id (if available)")
    private Long inventoryId;

    @Schema(description = "Price per piece per day from inventory")
    private java.math.BigDecimal pricePerPiecePerDay;

    @Schema(description = "Available quantity in inventory")
    private Integer stock;

    public static BoardGameDTO fromEntity(BoardGame game) {
        if (game == null) return null;
        return new BoardGameDTO(
            game.getId(),
            game.getDetailsName(),
            game.getDetailsThumbnail(),
            game.getDetailsDescription(),
            game.getDetailsMinPlayers(),
            game.getDetailsMaxPlayers(),
            game.getDetailsPlayingTime(),
            game.getDetailsYearPublished(),
            game.getDetailsMinAge(),
            game.getAttributesBoardgameCategory(),
            game.getStatsAverage(),
            null,
            null,
            null
        );
    }
}
