package cz.mendelu.boardow_backend.domain.user;

import java.util.Optional;
import org.springframework.data.repository.ListCrudRepository;

public interface UserAccountRepository extends ListCrudRepository<UserAccount, Long> {
    Optional<UserAccount> getByUsernameIs(String username);

	Optional<UserAccount> findByUsername(String username);

}

