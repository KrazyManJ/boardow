package cz.mendelu.boardow_backend.domain.order;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderEntityRepository extends JpaRepository<OrderEntity, Long> {

	List<OrderEntity> findByUser_Id(Long userId);

	List<OrderEntity> findByStatus_Name(String name);

	Page<OrderEntity> findByStatus_NameIn(List<String> names, Pageable pageable);

	@Query("SELECT o FROM OrderEntity o WHERE o.returnDate IS NULL")
	List<OrderEntity> findUnreturnedOrders();

	@Query(value = "SELECT * FROM orders o WHERE CAST(o.order_id AS TEXT) LIKE CONCAT(:prefix, '%')", nativeQuery = true)
	Page<OrderEntity> findByOrderIdPrefix(String prefix, Pageable pageable);

}

