package cz.mendelu.boardow_backend.domain.boardgame;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.ListCrudRepository;

public interface BoardGameRepository extends ListCrudRepository<BoardGame, Long> {
    Page<BoardGame> findAll(Pageable pageable);
    
    // Search by name (case-insensitive, contains)
    Page<BoardGame> findByDetailsNameContainingIgnoreCase(String name, Pageable pageable);
}
