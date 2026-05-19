package cz.mendelu.boardow_backend.domain.boardgame;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
    @Operation(summary = "List board games", description = "Returns a list of available board games")
    public List<BoardGameDTO> listGames() {
        return boardGameService.listAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get board game", description = "Returns details of a single board game by id")
    public BoardGameDTO getGame(@PathVariable("id") Long id) {
        return boardGameService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create board game", description = "Creates a new board game (admin only)")
    public BoardGameDTO createGame(@RequestBody BoardGameCreateDTO dto) {
        return boardGameService.create(dto);
}
}

