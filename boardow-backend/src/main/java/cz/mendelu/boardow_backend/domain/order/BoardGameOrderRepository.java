package cz.mendelu.boardow_backend.domain.order;

import org.springframework.data.repository.ListCrudRepository;

public interface BoardGameOrderRepository extends ListCrudRepository<BoardGameOrder, BoardGameOrderId> {
}
