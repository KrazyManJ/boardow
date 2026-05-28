package cz.mendelu.boardow_backend.domain.inventory;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.query.Param;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface InventoryRecordRepository extends ListCrudRepository<InventoryRecord, Long>, PagingAndSortingRepository<InventoryRecord, Long>, JpaSpecificationExecutor<InventoryRecord> {

	Optional<InventoryRecord> findFirstByBoardGame_Id(Long boardGameId);

	Page<InventoryRecord> findAll(Pageable pageable);

	// Find inventory records where the associated board game's category string contains the provided value (case-insensitive)
	Page<InventoryRecord> findByBoardGame_AttributesBoardgameCategoryContainingIgnoreCase(String category, Pageable pageable);

	// Return distinct raw category strings from board games that are referenced by inventory records
	@Query("SELECT DISTINCT bg.attributesBoardgameCategory FROM InventoryRecord ir JOIN ir.boardGame bg WHERE bg.attributesBoardgameCategory IS NOT NULL")
	List<String> findDistinctCategoriesRaw();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT ir FROM InventoryRecord ir WHERE ir.boardGame.id = :boardGameId")
	Optional<InventoryRecord> findByBoardGameIdForUpdate(@Param("boardGameId") Long boardGameId);

}

