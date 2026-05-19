package cz.mendelu.boardow_backend.domain.inventory;

import cz.mendelu.boardow_backend.domain.inventory.dto.InventoryRecordDTO;
import cz.mendelu.boardow_backend.domain.inventory.dto.InventoryRecordRequestDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/inventory")
@Tag(name = "Inventory", description = "Inventory management endpoints")
public class InventoryRecordController {

    private final InventoryRecordService inventoryRecordService;

    @GetMapping
    @Operation(summary = "List inventory records", description = "Returns all inventory records")
    public List<InventoryRecordDTO> listInventory() {
        return inventoryRecordService.listAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get inventory record", description = "Returns an inventory record by id")
    public InventoryRecordDTO getInventory(@PathVariable("id") Long id) {
        return inventoryRecordService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create inventory record", description = "Creates a new inventory record")
    public InventoryRecordDTO createInventory(@RequestBody InventoryRecordRequestDTO dto) {
        return inventoryRecordService.create(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update inventory record", description = "Updates an existing inventory record")
    public InventoryRecordDTO updateInventory(@PathVariable("id") Long id,
                                              @RequestBody InventoryRecordRequestDTO dto) {
        return inventoryRecordService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete inventory record", description = "Deletes an inventory record by id")
    public void deleteInventory(@PathVariable("id") Long id) {
        inventoryRecordService.delete(id);
    }
}

