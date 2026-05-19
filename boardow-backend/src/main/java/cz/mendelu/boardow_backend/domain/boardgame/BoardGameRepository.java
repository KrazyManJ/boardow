package cz.mendelu.boardow_backend.domain.boardgame;

import org.springframework.data.repository.ListCrudRepository;

public interface BoardGameRepository extends ListCrudRepository<BoardGame, Long> {
}
