package cz.mendelu.boardow_backend.domain.user;

import org.springframework.data.repository.ListCrudRepository;

import java.util.Optional;

public interface UserAccountRepository extends ListCrudRepository<UserAccount, Long> {
    Optional<UserAccount> getByUsernameIs(String username);
}

