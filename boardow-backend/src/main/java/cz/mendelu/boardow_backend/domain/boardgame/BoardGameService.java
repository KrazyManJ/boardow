package cz.mendelu.boardow_backend.domain.boardgame;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class BoardGameService {

    private final BoardGameRepository boardGameRepository;

    public BoardGameService(BoardGameRepository boardGameRepository) {
        this.boardGameRepository = boardGameRepository;
    }

    @Transactional
    public void saveMany(List<BoardGame> boardGames) {
        boardGameRepository.saveAll(boardGames);
    }

    public long count() {
        return boardGameRepository.count();
    }
}

