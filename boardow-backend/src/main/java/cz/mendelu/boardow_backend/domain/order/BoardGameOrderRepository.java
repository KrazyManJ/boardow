package cz.mendelu.boardow_backend.domain.order;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;

public interface BoardGameOrderRepository extends ListCrudRepository<BoardGameOrder, BoardGameOrderId> {

	@Query("SELECT bgo FROM BoardGameOrder bgo WHERE bgo.boardGame.id = :boardGameId AND bgo.order.returnDate IS NULL")
	List<BoardGameOrder> findUnreturnedOrdersByBoardGameId(@Param("boardGameId") Long boardGameId);

	List<BoardGameOrder> findByOrder_Id(Long orderId);

	@Query("SELECT bgo FROM BoardGameOrder bgo WHERE bgo.order.returnDate IS NULL")
	List<BoardGameOrder> findUnreturnedOrders();

	/**
	 * Used for warehouse statistics: counts only rentals that are already shipped/delivered.
	 *
	 * We intentionally exclude statuses like `created` and `paid` because the game is not in possession yet.
	 */
	@Query("SELECT bgo FROM BoardGameOrder bgo WHERE bgo.order.returnDate IS NULL AND bgo.order.status.name IN ('paid', 'delivered', 'returned', 'overdue')")
	List<BoardGameOrder> findRentedOrders();


	List<BoardGameOrder> findByOrder_DateBetween(LocalDateTime from, LocalDateTime to);

	List<BoardGameOrder> findByOrder_ReturnDateBetween(LocalDateTime from, LocalDateTime to);

	@Query("SELECT DISTINCT bgo.boardGame.id FROM BoardGameOrder bgo WHERE bgo.order.returnDate >= :since")
	List<Long> findDistinctBoardGameIdsByOrderReturnDateAfter(@Param("since") LocalDateTime since);
}
