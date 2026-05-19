package cz.mendelu.boardow_backend.domain.order;

import java.util.Optional;
import org.springframework.data.repository.ListCrudRepository;

public interface StatusRepository extends ListCrudRepository<Status, Long> {

	Optional<Status> findByName(String name);

}

