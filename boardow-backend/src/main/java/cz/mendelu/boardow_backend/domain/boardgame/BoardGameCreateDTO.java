package cz.mendelu.boardow_backend.domain.boardgame;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "Board game request payload")
public class BoardGameCreateDTO {

    @Schema(description = "Board game title", example = "Catan", required = true)
    @NotBlank
    private String name;

    @Schema(description = "Thumbnail URL for the board game", example = "https://example.com/catan.png")
    private String thumbnail;

    @Schema(description = "Game description", example = "Classic trading and building game")
    private String description;

    @Schema(description = "Minimum number of players", example = "3")
    private String minPlayers;

    @Schema(description = "Maximum number of players", example = "4")
    private String maxPlayers;

    @Schema(description = "Typical playing time", example = "60 min")
    private String playingTime;

    @Schema(description = "Publication year", example = "1995")
    private String yearPublished;
}
