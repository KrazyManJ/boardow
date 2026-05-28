package cz.mendelu.boardow_backend.domain.inventory;

import cz.mendelu.boardow_backend.domain.inventory.dto.InventoryRecordDTO;
import cz.mendelu.boardow_backend.domain.inventory.dto.InventoryRecordRequestDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @Operation(
            summary = "List inventory records",
            description = "Returns all inventory records",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Inventory records retrieved successfully",
                            content = @Content(array = @ArraySchema(schema = @Schema(implementation = InventoryRecordDTO.class))))
            }
    )
        public org.springframework.data.domain.Page<InventoryRecordDTO> listInventory(
                        @RequestParam(value = "page", defaultValue = "0") int page,
                        @RequestParam(value = "size", defaultValue = "10") int size
        ) {
                        return inventoryRecordService.listPage(page, size);
        }

            @GetMapping(params = "category")
            @Operation(
                    summary = "List inventory records filtered by category",
                    description = "Returns inventory records where the associated board game's categories contain the given value",
                    responses = {
                            @ApiResponse(responseCode = "200", description = "Inventory records retrieved successfully",
                                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = InventoryRecordDTO.class))))
                    }
            )
            public org.springframework.data.domain.Page<InventoryRecordDTO> listInventoryByCategory(
                    @RequestParam(value = "category") String category,
                    @RequestParam(value = "page", defaultValue = "0") int page,
                    @RequestParam(value = "size", defaultValue = "10") int size
            ) {
                return inventoryRecordService.listPage(page, size, category);
            }

            @GetMapping("/categories")
            @Operation(
                    summary = "List available categories",
                    description = "Returns a deduplicated list of categories derived from board games present in inventory",
                    responses = {
                            @ApiResponse(responseCode = "200", description = "Categories retrieved successfully",
                                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = String.class))))
                    }
            )
            public List<String> getAvailableCategories() {
                return inventoryRecordService.getAvailableCategories();
            }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get inventory record",
            description = "Returns an inventory record by id",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Inventory record found",
                            content = @Content(schema = @Schema(implementation = InventoryRecordDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Inventory record not found", content = @Content)
            }
    )
    public InventoryRecordDTO getInventory(@Parameter(description = "Inventory record identifier", required = true, example = "1") @PathVariable("id") Long id) {
        return inventoryRecordService.getById(id);
    }

    @GetMapping("/by-game/{gameId}")
    @Operation(
            summary = "Get inventory record by board game id",
            description = "Returns the first inventory record for the given board game id",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Inventory record found",
                            content = @Content(schema = @Schema(implementation = InventoryRecordDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Inventory record not found", content = @Content)
            }
    )
    public InventoryRecordDTO getByGameId(@Parameter(description = "Board game identifier", required = true, example = "1") @PathVariable("gameId") Long gameId) {
        return inventoryRecordService.getByBoardGameId(gameId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Create inventory record",
            description = "Creates a new inventory record",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Inventory record values",
                    required = true,
                    content = @Content(schema = @Schema(implementation = InventoryRecordRequestDTO.class))
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Inventory record created successfully",
                            content = @Content(schema = @Schema(implementation = InventoryRecordDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content)
            }
    )
    public InventoryRecordDTO createInventory(@RequestBody InventoryRecordRequestDTO dto) {
        return inventoryRecordService.create(dto);
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Update inventory record",
            description = "Updates an existing inventory record",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Updated inventory record values",
                    required = true,
                    content = @Content(schema = @Schema(implementation = InventoryRecordRequestDTO.class))
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Inventory record updated successfully",
                            content = @Content(schema = @Schema(implementation = InventoryRecordDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Inventory record not found", content = @Content),
                    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content)
            }
    )
    public InventoryRecordDTO updateInventory(@Parameter(description = "Inventory record identifier", required = true, example = "1") @PathVariable("id") Long id,
                                              @RequestBody InventoryRecordRequestDTO dto) {
        return inventoryRecordService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Delete inventory record",
            description = "Deletes an inventory record by id",
            responses = {
                    @ApiResponse(responseCode = "204", description = "Inventory record deleted successfully", content = @Content),
                    @ApiResponse(responseCode = "404", description = "Inventory record not found", content = @Content)
            }
    )
    public void deleteInventory(@Parameter(description = "Inventory record identifier", required = true, example = "1") @PathVariable("id") Long id) {
        inventoryRecordService.delete(id);
    }
}

