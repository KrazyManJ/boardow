package cz.mendelu.boardow_backend.domain.boardgame;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
public class BoardGameService {

    private final BoardGameRepository boardGameRepository;
    private final CacheManager cacheManager;
    private final cz.mendelu.boardow_backend.domain.inventory.InventoryRecordRepository inventoryRecordRepository;

    public BoardGameService(BoardGameRepository boardGameRepository, CacheManager cacheManager,
                            cz.mendelu.boardow_backend.domain.inventory.InventoryRecordRepository inventoryRecordRepository) {
        this.boardGameRepository = boardGameRepository;
        this.cacheManager = cacheManager;
        this.inventoryRecordRepository = inventoryRecordRepository;
    }

    @Transactional
    public void saveMany(List<BoardGame> boardGames) {
        boardGameRepository.saveAll(boardGames);
        CacheUtils.evictAllAfterCommit(cacheManager, "boardgames");
    }

    public long count() {
        return boardGameRepository.count();
    }

    @Cacheable("boardgames")
    public List<BoardGameDTO> listAll() {
        return boardGameRepository.findAll()
                .stream()
                .map(BoardGameDTO::fromEntity)
                .toList();
    }

    public List<BoardGameDTO> listPage(int page, int size) {
        Page<BoardGame> boardGamePage = boardGameRepository.findAll(PageRequest.of(page, size));
        return boardGamePage.map(BoardGameDTO::fromEntity).toList();
    }

    @Cacheable(value = "boardgames", key = "#id")
    public BoardGameDTO getById(Long id) {
        BoardGame game = boardGameRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "BoardGame not found: " + id));
        BoardGameDTO dto = BoardGameDTO.fromEntity(game);
        // try to find an inventory record and populate inventory fields
        inventoryRecordRepository.findFirstByBoardGame_Id(id).ifPresent(inv -> {
            dto.setInventoryId(inv.getId());
            dto.setPricePerPiecePerDay(inv.getPricePerPiecePerDay());
            dto.setStock(inv.getQuantity());
        });
        return dto;
    }

    public BoardGameDTO create(BoardGameCreateDTO dto) {
        if(dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "BoardGame must not be null");
        }
        BoardGame game = new BoardGame();
        game.setDetailsName(dto.getName());
        game.setDetailsThumbnail(dto.getThumbnail());
        game.setDetailsDescription(dto.getDescription());
        game.setDetailsMinPlayers(dto.getMinPlayers());
        game.setDetailsMaxPlayers(dto.getMaxPlayers());
        game.setDetailsPlayingTime(dto.getPlayingTime());
        game.setDetailsYearPublished(dto.getYearPublished());

        log.debug(game.toString());

        BoardGame saved = boardGameRepository.save(game);
        BoardGameDTO dtoOut = BoardGameDTO.fromEntity(saved);
        CacheUtils.evictAllAfterCommit(cacheManager, "boardgames");
        CacheUtils.putAfterCommit(cacheManager, "boardgames", saved.getId(), dtoOut);
        return dtoOut;
    }

    public org.springframework.data.domain.Page<BoardGameDTO> search(String query, int page, int size) {
        org.springframework.data.domain.Page<BoardGame> result = boardGameRepository.findByDetailsNameContainingIgnoreCase(query, org.springframework.data.domain.PageRequest.of(page, size));
        return result.map(BoardGameDTO::fromEntity);
    }
}

