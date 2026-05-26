package cz.mendelu.boardow_backend.domain.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final AddressRepository addressRepository;

    public Optional<UserAccount> findByUsername(String username) {
        return userAccountRepository.getByUsernameIs(username);
    }
}

