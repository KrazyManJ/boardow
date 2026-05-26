package cz.mendelu.boardow_backend.domain.user;

import com.nimbusds.jwt.JWT;
import cz.mendelu.boardow_backend.domain.user.dto.ProfileUpdateRequest;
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

    @Transactional
    public UserInfo updateProfile(JwtUser jwtUser, ProfileUpdateRequest profileUpdateRequest) {
        String username = jwtUser.getUsername();
        UserAccount user = userAccountRepository.findByUsername(username).orElseGet(() -> {
            UserAccount userAccount = new UserAccount();
            userAccount.setUsername(username);
            return userAccount;
        });

        user.setEmail(profileUpdateRequest.getEmail());
        user.setFirstName(profileUpdateRequest.getFirstName());
        user.setLastName(profileUpdateRequest.getLastName());
        user.setPhoneNumber(profileUpdateRequest.getPhoneNumber());

        Address address = profileUpdateRequest.getAddress().toAddress();
        addressRepository.save(address);
        user.setAddress(address);

        userAccountRepository.save(user);
        CacheUtils.evictAfterCommit(cacheManager, "users", username);
        CacheUtils.evictAfterCommit(cacheManager, "userProfiles", username);
        return UserInfo.from(user);
    }

    @Cacheable(value = "userProfiles", key = "#jwtUser.username")
    public UserInfo getProfile(JwtUser jwtUser) {
        Optional<UserAccount> opt = userAccountRepository.findByUsername(jwtUser.getUsername());
        if (opt.isPresent()) {
            return UserInfo.from(opt.get());
        }
        return jwtUser.toUserInfo();
    }
}

