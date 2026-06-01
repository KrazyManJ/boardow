package cz.mendelu.boardow_backend.domain.inventory;

import cz.mendelu.boardow_backend.domain.boardgame.BoardGame;
import cz.mendelu.boardow_backend.domain.boardgame.BoardGameRepository;
import cz.mendelu.boardow_backend.domain.inventory.dto.InventoryRecordDTO;
import cz.mendelu.boardow_backend.domain.inventory.dto.InventoryRecordRequestDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.CacheManager;
import cz.mendelu.boardow_backend.utils.CacheUtils;

import java.util.List;
import java.util.Arrays;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

@Service
@Transactional
@Slf4j
public class InventoryRecordService {

    private final InventoryRecordRepository inventoryRecordRepository;
    private final BoardGameRepository boardGameRepository;
    private final cz.mendelu.boardow_backend.domain.order.BoardGameOrderRepository boardGameOrderRepository;
    private final InventoryStockService inventoryStockService;
    private final CacheManager cacheManager;

    public InventoryRecordService(InventoryRecordRepository inventoryRecordRepository,
                                  BoardGameRepository boardGameRepository,
                                  CacheManager cacheManager,
                                  cz.mendelu.boardow_backend.domain.order.BoardGameOrderRepository boardGameOrderRepository,
                                  InventoryStockService inventoryStockService) {
        this.inventoryRecordRepository = inventoryRecordRepository;
        this.boardGameRepository = boardGameRepository;
        this.cacheManager = cacheManager;
        this.boardGameOrderRepository = boardGameOrderRepository;
        this.inventoryStockService = inventoryStockService;
    }

    private static final java.util.List<String> ACTIVE_ORDER_STATUSES = java.util.List.of("created", "paid", "sent", "delivered", "overdue");

    @Cacheable("inventoryRecords")
    public List<InventoryRecordDTO> listAll() {
        List<InventoryRecord> records = inventoryRecordRepository.findAll();
        List<Long> ids = records.stream().map(r -> r.getBoardGame() == null ? null : r.getBoardGame().getId()).filter(java.util.Objects::nonNull).distinct().toList();
        java.util.Map<Long, Integer> activeMap = inventoryStockService.computeAvailableStockForBoardGameIds(ids);

        return records.stream().map(r -> {
            InventoryRecordDTO dto = InventoryRecordDTO.fromEntity(r);
            Long bgId = r.getBoardGame() == null ? null : r.getBoardGame().getId();
            int active = bgId == null ? 0 : activeMap.getOrDefault(bgId, 0);
            dto.setAvailableStock(Math.max(0, (r.getQuantity() == null ? 0 : r.getQuantity()) - active));
            return dto;
        }).toList();
    }

    public org.springframework.data.domain.Page<InventoryRecordDTO> listPage(int page, int size) {
        org.springframework.data.domain.Page<InventoryRecord> result = inventoryRecordRepository.findAll(org.springframework.data.domain.PageRequest.of(page, size));
        // compute available stock for page content
        List<InventoryRecord> content = result.getContent();
        List<Long> ids = content.stream().map(r -> r.getBoardGame() == null ? null : r.getBoardGame().getId()).filter(java.util.Objects::nonNull).distinct().toList();
        java.util.Map<Long, Integer> activeMap = inventoryStockService.computeAvailableStockForBoardGameIds(ids);

        return result.map(r -> {
            InventoryRecordDTO dto = InventoryRecordDTO.fromEntity(r);
            Long bgId = r.getBoardGame() == null ? null : r.getBoardGame().getId();
            int active = bgId == null ? 0 : activeMap.getOrDefault(bgId, 0);
            dto.setAvailableStock(Math.max(0, (r.getQuantity() == null ? 0 : r.getQuantity()) - active));
            return dto;
        });
    }

    public org.springframework.data.domain.Page<InventoryRecordDTO> listPage(int page, int size, String category, String search) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        org.springframework.data.domain.Page<InventoryRecord> result;

        Specification<InventoryRecord> finalSpec = null;

        if (category != null && !category.trim().isEmpty()) {
            String trimmed = category.trim();
            String[] parts = Arrays.stream(trimmed.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toArray(String[]::new);
            if (parts.length == 1) {
                Specification<InventoryRecord> catSpec = (root, query, cb) -> cb.like(cb.lower(root.join("boardGame").get("attributesBoardgameCategory")), "%" + parts[0].toLowerCase() + "%");
                finalSpec = catSpec;
            } else {
                Specification<InventoryRecord> catSpec = (root, query, cb) -> {
                    Join<Object, Object> bg = root.join("boardGame");
                    Predicate[] preds = Arrays.stream(parts)
                            .map(p -> cb.like(cb.lower(bg.get("attributesBoardgameCategory")), "%" + p.toLowerCase() + "%"))
                            .toArray(Predicate[]::new);
                    return cb.or(preds);
                };
                finalSpec = catSpec;
            }
        }

        if (search != null && !search.trim().isEmpty()) {
            String q = search.trim().toLowerCase();
            Specification<InventoryRecord> searchSpec = (root, query, cb) -> cb.like(cb.lower(root.join("boardGame").get("detailsName")), "%" + q + "%");
            if (finalSpec == null) finalSpec = searchSpec;
            else finalSpec = finalSpec.and(searchSpec);
        }

        if (finalSpec == null) {
            result = inventoryRecordRepository.findAll(pageable);
        } else {
            result = inventoryRecordRepository.findAll(finalSpec, pageable);
        }

        // batch compute active orders per board game to avoid N+1
        List<InventoryRecord> content = result.getContent();
        List<Long> ids2 = content.stream().map(r -> r.getBoardGame() == null ? null : r.getBoardGame().getId()).filter(java.util.Objects::nonNull).distinct().toList();
        java.util.Map<Long, Integer> activeMap2 = inventoryStockService.computeAvailableStockForBoardGameIds(ids2);

        return result.map(r -> {
            InventoryRecordDTO dto = InventoryRecordDTO.fromEntity(r);
            Long bgId = r.getBoardGame() == null ? null : r.getBoardGame().getId();
            int active = bgId == null ? 0 : activeMap2.getOrDefault(bgId, 0);
            dto.setAvailableStock(Math.max(0, (r.getQuantity() == null ? 0 : r.getQuantity()) - active));
            return dto;
        });
    }

    /**
     * Returns a deduplicated, sorted list of available categories derived from board game category CSV fields
     */
    @org.springframework.cache.annotation.Cacheable(value = "inventoryCategories")
    public List<String> getAvailableCategories() {
        List<String> raws = inventoryRecordRepository.findDistinctCategoriesRaw();
        java.util.Set<String> set = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String raw : raws) {
            if (raw == null) continue;
            String[] parts = raw.split(",");
            for (String p : parts) {
                String t = p.trim();
                if (!t.isEmpty()) set.add(t);
            }
        }
        return new java.util.ArrayList<>(set);
    }

    @Cacheable(value = "inventoryRecords", key = "#id")
    public InventoryRecordDTO getById(Long id) {
        InventoryRecord inventoryRecord = inventoryRecordRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "InventoryRecord not found: " + id));
        InventoryRecordDTO dto = InventoryRecordDTO.fromEntity(inventoryRecord);
        dto.setAvailableStock(inventoryStockService.computeAvailableStock(inventoryRecord));
        return dto;
    }

    public InventoryRecordDTO getByBoardGameId(Long boardGameId) {
        InventoryRecord inv = inventoryRecordRepository.findFirstByBoardGame_Id(boardGameId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "InventoryRecord not found for board game: " + boardGameId));
        InventoryRecordDTO dto = InventoryRecordDTO.fromEntity(inv);
        dto.setAvailableStock(inventoryStockService.computeAvailableStock(inv));
        return dto;
    }

    public InventoryRecordDTO create(InventoryRecordRequestDTO dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Inventory record payload is required");
        }

        InventoryRecord inventoryRecord = new InventoryRecord();
        mapRequestToEntity(inventoryRecord, dto);

        InventoryRecord saved = inventoryRecordRepository.save(inventoryRecord);
        InventoryRecordDTO out = InventoryRecordDTO.fromEntity(saved);
        out.setAvailableStock(inventoryStockService.computeAvailableStock(saved));
        CacheUtils.evictAllAfterCommit(cacheManager, "inventoryRecords");
        CacheUtils.putAfterCommit(cacheManager, "inventoryRecords", saved.getId(), out);
        return out;
    }

    public InventoryRecordDTO update(Long id, InventoryRecordRequestDTO dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Inventory record payload is required");
        }

        InventoryRecord inventoryRecord = inventoryRecordRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "InventoryRecord not found: " + id));

        mapRequestToEntity(inventoryRecord, dto);
        InventoryRecord updated = inventoryRecordRepository.save(inventoryRecord);
        InventoryRecordDTO out = InventoryRecordDTO.fromEntity(updated);
        CacheUtils.evictAfterCommit(cacheManager, "inventoryRecords", id);
        CacheUtils.evictAllAfterCommit(cacheManager, "inventoryRecords");
        CacheUtils.putAfterCommit(cacheManager, "inventoryRecords", id, out);
        return out;
    }

    public void delete(Long id) {
        if (!inventoryRecordRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "InventoryRecord not found: " + id);
        }
        inventoryRecordRepository.deleteById(id);
        CacheUtils.evictAfterCommit(cacheManager, "inventoryRecords", id);
        CacheUtils.evictAllAfterCommit(cacheManager, "inventoryRecords");
    }

    private void mapRequestToEntity(InventoryRecord inventoryRecord, InventoryRecordRequestDTO dto) {
        inventoryRecord.setQuantity(dto.getQuantity());
        inventoryRecord.setPricePerPiecePerDay(dto.getPricePerPiecePerDay());
        inventoryRecord.setBoardGame(resolveBoardGame(dto.getBoardGameId()));
    }

    private BoardGame resolveBoardGame(Long boardGameId) {
        if (boardGameId == null) {
            return null;
        }
        return boardGameRepository.findById(boardGameId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "BoardGame not found: " + boardGameId));
    }
}

