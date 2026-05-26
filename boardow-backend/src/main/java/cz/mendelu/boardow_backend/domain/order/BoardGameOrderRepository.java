package cz.mendelu.boardow_backend.domain.order;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;

public interface BoardGameOrderRepository extends ListCrudRepository<BoardGameOrder, BoardGameOrderId> {

	@Query("SELECT bgo FROM BoardGameOrder bgo WHERE bgo.boardGame.id = :boardGameId AND bgo.order.returnDate IS NULL")
	List<BoardGameOrder> findUnreturnedOrdersByBoardGameId(@Param("boardGameId") Long boardGameId);

	List<BoardGameOrder> findByOrder_Id(Long orderId);
}
