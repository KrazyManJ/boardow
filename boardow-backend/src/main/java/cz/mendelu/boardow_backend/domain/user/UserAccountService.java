package cz.mendelu.boardow_backend.domain.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.CacheManager;
import cz.mendelu.boardow_backend.utils.CacheUtils;

import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final AddressRepository addressRepository;
    private final CacheManager cacheManager;

    public void updateProfile(String username, ProfileUpdateRequest body) {
        UserAccount user = userAccountRepository.findByUsername(username).orElseGet(() -> {
            UserAccount ua = new UserAccount();
            ua.setUsername(username);
            return ua;
        });

        user.setFirstName(body.getFirstName());
        user.setLastName(body.getLastName());
        user.setPhoneNumber(body.getPhone());

        if (body.getAddress() != null) {
            ProfileUpdateRequest.AddressDto a = body.getAddress();
            Address addr = null;
            if (user.getAddress() != null) addr = user.getAddress();
            else addr = new Address();

            addr.setCity(a.getCity());
            addr.setStreet(a.getStreet());
            try {
                addr.setStreetNumber(a.getBuildingNo() != null ? Integer.parseInt(a.getBuildingNo()) : null);
            } catch (NumberFormatException e) {
                addr.setStreetNumber(null);
            }
            try {
                addr.setZipCode(a.getZip() != null ? Integer.parseInt(a.getZip()) : null);
            } catch (NumberFormatException e) {
                addr.setZipCode(null);
            }

            Address saved = addressRepository.save(addr);
            user.setAddress(saved);
        }

        userAccountRepository.save(user);
        CacheUtils.evictAfterCommit(cacheManager, "users", username);
        CacheUtils.evictAfterCommit(cacheManager, "userProfiles", username);
    }

    @Cacheable(value = "userProfiles", key = "#username")
    public java.util.Map<String, Object> getProfile(String username, org.springframework.security.oauth2.jwt.Jwt jwt) {
        java.util.Optional<UserAccount> opt = userAccountRepository.findByUsername(username);
        if (opt.isPresent()) {
            UserAccount user = opt.get();
            java.util.Map<String, Object> result = new java.util.HashMap<>();
            result.put("userId", user.getId() == null ? jwt == null ? null : jwt.getSubject() : user.getId());
            result.put("username", user.getUsername());
            result.put("email", user.getEmail() == null && jwt != null ? jwt.getClaimAsString("email") : user.getEmail());
            result.put("firstName", user.getFirstName());
            result.put("lastName", user.getLastName());
            result.put("phone", user.getPhoneNumber());
            if (user.getAddress() != null) {
                java.util.Map<String, Object> a = new java.util.HashMap<>();
                a.put("city", user.getAddress().getCity());
                a.put("street", user.getAddress().getStreet());
                a.put("zip", user.getAddress().getZipCode() == null ? null : String.valueOf(user.getAddress().getZipCode()));
                a.put("buildingNo", user.getAddress().getStreetNumber() == null ? null : String.valueOf(user.getAddress().getStreetNumber()));
                result.put("address", a);
            }
            return result;
        }

        // fallback to JWT claims
        if (jwt == null) return java.util.Map.of();
        return java.util.Map.of(
                "userId", jwt.getSubject(),
                "username", jwt.getClaimAsString("preferred_username"),
                "email", jwt.getClaimAsString("email"),
                "firstName", jwt.getClaimAsString("given_name"),
                "lastName", jwt.getClaimAsString("family_name")
        );
    }

    @Cacheable(value = "users", key = "#username")
    public Optional<UserAccount> findByUsername(String username) {
        return userAccountRepository.getByUsernameIs(username);
    }
}

