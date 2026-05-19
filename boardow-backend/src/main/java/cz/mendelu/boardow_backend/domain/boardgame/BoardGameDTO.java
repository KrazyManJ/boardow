package cz.mendelu.boardow_backend.domain.boardgame;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BoardGameDTO {
    private Long id;
    private String name;
    private String thumbnail;
    private String description;
    private String minPlayers;
    private String maxPlayers;
    private String playingTime;
    private String yearPublished;
    private String averageRating;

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
                game.getStatsAverage()
        );
    }
}
