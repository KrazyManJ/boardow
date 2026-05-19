package cz.mendelu.boardow_backend.domain.boardgame;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class BoardGameCreateDTO {

    @NotBlank
    private String name;

    private String thumbnail;
    private String description;
    private String minPlayers;
    private String maxPlayers;
    private String playingTime;
    private String yearPublished;
}
