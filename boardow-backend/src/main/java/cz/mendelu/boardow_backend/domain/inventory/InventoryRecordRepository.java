package cz.mendelu.boardow_backend.domain.inventory;

import java.util.Optional;
import org.springframework.data.repository.ListCrudRepository;

public interface InventoryRecordRepository extends ListCrudRepository<InventoryRecord, Long> {

	Optional<InventoryRecord> findByBoardGame_Id(Long boardGameId);

}

