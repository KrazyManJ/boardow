package cz.mendelu.boardow_backend.domain.order;

import java.util.List;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Query;

public interface OrderEntityRepository extends ListCrudRepository<OrderEntity, Long> {

	List<OrderEntity> findByUser_Id(Long userId);

	List<OrderEntity> findByStatus_Name(String name);

	@Query("SELECT o FROM OrderEntity o WHERE o.returnDate IS NULL")
	List<OrderEntity> findUnreturnedOrders();

}

