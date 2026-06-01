package cz.mendelu.boardow_backend.domain.order;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;

public interface BoardGameOrderRepository extends ListCrudRepository<BoardGameOrder, BoardGameOrderId> {

	List<BoardGameOrder> findByOrder_Id(Long orderId);


	@Query("SELECT bgo FROM BoardGameOrder bgo WHERE bgo.order.status.id IN (2, 3, 4, 7)")
	List<BoardGameOrder> findRentedOrders();


	List<BoardGameOrder> findByOrder_DateBetween(LocalDateTime from, LocalDateTime to);

	@Query("SELECT COALESCE(SUM(bgo.quantity),0) FROM BoardGameOrder bgo WHERE bgo.boardGame.id = :boardGameId AND lower(bgo.order.status.name) IN :names")
	Integer sumActiveQuantityByBoardGameId(@Param("boardGameId") Long boardGameId, @Param("names") List<String> names);

	@Query("SELECT bgo.boardGame.id, COALESCE(SUM(bgo.quantity),0) FROM BoardGameOrder bgo WHERE bgo.boardGame.id IN :ids AND lower(bgo.order.status.name) IN :names GROUP BY bgo.boardGame.id")
	List<Object[]> sumActiveQuantitiesByBoardGameIds(@Param("ids") List<Long> ids, @Param("names") List<String> names);
}
