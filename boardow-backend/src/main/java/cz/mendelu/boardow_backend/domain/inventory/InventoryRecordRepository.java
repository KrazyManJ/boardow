package cz.mendelu.boardow_backend.domain.inventory;

import org.springframework.data.repository.ListCrudRepository;

public interface InventoryRecordRepository extends ListCrudRepository<InventoryRecord, Long> {
}

