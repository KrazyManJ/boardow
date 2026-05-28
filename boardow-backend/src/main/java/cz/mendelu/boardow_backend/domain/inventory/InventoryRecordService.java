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

@Service
@Transactional
@Slf4j
public class InventoryRecordService {

    private final InventoryRecordRepository inventoryRecordRepository;
    private final BoardGameRepository boardGameRepository;
    private final CacheManager cacheManager;

    public InventoryRecordService(InventoryRecordRepository inventoryRecordRepository,
                                  BoardGameRepository boardGameRepository,
                                  CacheManager cacheManager) {
        this.inventoryRecordRepository = inventoryRecordRepository;
        this.boardGameRepository = boardGameRepository;
        this.cacheManager = cacheManager;
    }

    @Cacheable("inventoryRecords")
    public List<InventoryRecordDTO> listAll() {
        return inventoryRecordRepository.findAll()
                .stream()
                .map(InventoryRecordDTO::fromEntity)
                .toList();
    }

    public org.springframework.data.domain.Page<InventoryRecordDTO> listPage(int page, int size) {
        org.springframework.data.domain.Page<InventoryRecord> result = inventoryRecordRepository.findAll(org.springframework.data.domain.PageRequest.of(page, size));
        return result.map(InventoryRecordDTO::fromEntity);
    }

    @Cacheable(value = "inventoryRecords", key = "#id")
    public InventoryRecordDTO getById(Long id) {
        InventoryRecord inventoryRecord = inventoryRecordRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "InventoryRecord not found: " + id));
        return InventoryRecordDTO.fromEntity(inventoryRecord);
    }

    public InventoryRecordDTO getByBoardGameId(Long boardGameId) {
        InventoryRecord inv = inventoryRecordRepository.findFirstByBoardGame_Id(boardGameId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "InventoryRecord not found for board game: " + boardGameId));
        return InventoryRecordDTO.fromEntity(inv);
    }

    public InventoryRecordDTO create(InventoryRecordRequestDTO dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Inventory record payload is required");
        }

        InventoryRecord inventoryRecord = new InventoryRecord();
        mapRequestToEntity(inventoryRecord, dto);

        InventoryRecord saved = inventoryRecordRepository.save(inventoryRecord);
        InventoryRecordDTO out = InventoryRecordDTO.fromEntity(saved);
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

