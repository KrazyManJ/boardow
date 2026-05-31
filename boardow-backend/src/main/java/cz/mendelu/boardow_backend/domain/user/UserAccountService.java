package cz.mendelu.boardow_backend.domain.user;

import cz.mendelu.boardow_backend.domain.user.dto.UserAccountRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.CacheManager;
import cz.mendelu.boardow_backend.utils.CacheUtils;

import java.util.Optional;
import cz.mendelu.boardow_backend.domain.user.dto.UserInfo;

@Service
@Transactional
@RequiredArgsConstructor
public class UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final AddressRepository addressRepository;
    private final CacheManager cacheManager;

    @Cacheable(value = "userProfiles", key = "#jwtUser.username")
    public UserInfo getProfile(JwtUser jwtUser) {
        Optional<UserAccount> opt = userAccountRepository.findByUsername(jwtUser.getUsername());
        return opt.map(dbUser -> UserInfo.fromCombinationOf(jwtUser, dbUser))
                .orElseGet(() -> UserInfo.from(jwtUser));
    }

    @Transactional
    public UserInfo updateProfile(JwtUser jwtUser, UserAccountRequest userAccountRequest) {
        String username = jwtUser.getUsername();
        UserAccount user = userAccountRepository.findByUsername(username).orElseGet(jwtUser::toNewUserAccount);

        userAccountRequest.updateAccountFromThis(user, addressInfo -> {
            Optional<Address> databaseAddress = addressRepository.getAddressByCityAndStreetAndZipCodeAndStreetNumber(
                    addressInfo.getCity(), addressInfo.getStreet(), addressInfo.getZipCode(), addressInfo.getStreetNumber()
            );
            if (!databaseAddress.isPresent()) {
                Address newAddress = addressInfo.toAddress();
                addressRepository.save(newAddress);
                return newAddress;
            }
            return databaseAddress.get();
        });
        userAccountRepository.save(user);
        CacheUtils.evictAfterCommit(cacheManager, "users", username);
        CacheUtils.evictAfterCommit(cacheManager, "userProfiles", username);
        return UserInfo.fromCombinationOf(jwtUser, user);
    }
}

