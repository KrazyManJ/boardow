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

	@Query("SELECT bgo FROM BoardGameOrder bgo WHERE bgo.order.returnDate IS NULL AND bgo.order.status.name IN ('paid', 'delivered', 'returned', 'overdue')")
	List<BoardGameOrder> findRentedOrders();


	List<BoardGameOrder> findByOrder_DateBetween(LocalDateTime from, LocalDateTime to);

	List<BoardGameOrder> findByOrder_ReturnDateBetween(LocalDateTime from, LocalDateTime to);

	@Query("SELECT DISTINCT bgo.boardGame.id FROM BoardGameOrder bgo WHERE bgo.order.returnDate >= :since")
	List<Long> findDistinctBoardGameIdsByOrderReturnDateAfter(@Param("since") LocalDateTime since);

	@Query("SELECT COALESCE(SUM(bgo.quantity),0) FROM BoardGameOrder bgo WHERE bgo.boardGame.id = :boardGameId AND lower(bgo.order.status.name) IN :names")
	Integer sumActiveQuantityByBoardGameId(@Param("boardGameId") Long boardGameId, @Param("names") List<String> names);

	@Query("SELECT bgo.boardGame.id, COALESCE(SUM(bgo.quantity),0) FROM BoardGameOrder bgo WHERE bgo.boardGame.id IN :ids AND lower(bgo.order.status.name) IN :names GROUP BY bgo.boardGame.id")
	List<Object[]> sumActiveQuantitiesByBoardGameIds(@Param("ids") List<Long> ids, @Param("names") List<String> names);
}
