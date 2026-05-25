package cz.mendelu.boardow_backend.domain.inventory;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface InventoryRecordRepository extends ListCrudRepository<InventoryRecord, Long>, PagingAndSortingRepository<InventoryRecord, Long> {

	Optional<InventoryRecord> findFirstByBoardGame_Id(Long boardGameId);

	Page<InventoryRecord> findAll(Pageable pageable);

}

