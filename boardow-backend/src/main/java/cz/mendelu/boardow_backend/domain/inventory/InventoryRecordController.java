package cz.mendelu.boardow_backend.domain.inventory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("inventory/")
public class InventoryRecordController {

    private final InventoryRecordService inventoryRecordService;

    @Autowired
    public InventoryRecordController(InventoryRecordService inventoryRecordService) {
        this.inventoryRecordService = inventoryRecordService;
    }
}

