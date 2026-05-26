package cz.mendelu.boardow_backend.domain.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;

import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final AddressRepository addressRepository;

    @Cacheable(value = "users", key = "#username")
    public Optional<UserAccount> findByUsername(String username) {
        return userAccountRepository.getByUsernameIs(username);
    }
}

