package cz.mendelu.boardow_backend.domain.inventory;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/public/inventory")
@RequiredArgsConstructor
public class PublicInventoryController {

    private final InventoryRecordService inventoryRecordService;

    @GetMapping("/categories")
    public org.springframework.http.ResponseEntity<List<String>> getAvailableCategories() {
        List<String> cats = inventoryRecordService.getAvailableCategories();
        return org.springframework.http.ResponseEntity.ok()
                .cacheControl(org.springframework.http.CacheControl.maxAge(java.time.Duration.ofHours(1)).cachePublic())
                .body(cats);
    }
}
