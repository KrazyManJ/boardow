package cz.mendelu.boardow_backend.domain.user;

import org.springframework.data.repository.ListCrudRepository;

public interface UserAccountRepository extends ListCrudRepository<UserAccount, Long> {
}

