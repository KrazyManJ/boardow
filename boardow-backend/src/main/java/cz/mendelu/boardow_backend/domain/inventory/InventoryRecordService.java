package cz.mendelu.boardow_backend.domain.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InventoryRecordService {

    private final InventoryRecordRepository inventoryRecordRepository;

    public InventoryRecordService(InventoryRecordRepository inventoryRecordRepository) {
        this.inventoryRecordRepository = inventoryRecordRepository;
    }
}

