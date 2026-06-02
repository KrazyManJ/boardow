package cz.mendelu.boardow_backend.domain.boardgame;

import cz.mendelu.boardow_backend.domain.boardgame.dto.BoardGameDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.data.domain.Page;

@Slf4j
@RestController
@Validated
@RequestMapping("/games")
@Tag(name = "Board Games", description = "Operations for board games")
public class BoardGameController {

    private final BoardGameService boardGameService;

    @Autowired
    public BoardGameController(BoardGameService boardGameService) {
        this.boardGameService = boardGameService;
    }

    @GetMapping
    @Operation(
            summary = "List board games",
            description = "Returns a list of available board games",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Board games retrieved successfully",
                            content = @Content(array = @ArraySchema(schema = @Schema(implementation = BoardGameDTO.class))))
            }
    )
    public List<BoardGameDTO> listGames(
            @Parameter(description = "Page number (zero-based)", required = false, example = "0")
            @RequestParam(value = "page", defaultValue = "0") int page,
            @Parameter(description = "Number of games to return", required = false, example = "10")
            @RequestParam(value = "size", defaultValue = "10") int size
    ) {
        return boardGameService.listPage(page, size);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get board game",
            description = "Returns details of a single board game by id",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Board game found",
                            content = @Content(schema = @Schema(implementation = BoardGameDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Board game not found", content = @Content)
            }
    )
    public BoardGameDTO getGame(@PathVariable @Parameter(description = "Board game identifier", required = true, example = "1") Long id) {
        return boardGameService.getById(id);
    }

    @PostMapping("/search")
    @Operation(
            summary = "Search board games",
            description = "Searches board games by name (contains, case-insensitive)",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Search results",
                            content = @Content(schema = @Schema(implementation = BoardGameDTO.class)))
            }
    )
        public Page<BoardGameDTO> searchGames(
            @Parameter(description = "Search query", required = true) @RequestParam("query") String query,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size
    ) {
        return boardGameService.search(query, page, size);
    }
}

