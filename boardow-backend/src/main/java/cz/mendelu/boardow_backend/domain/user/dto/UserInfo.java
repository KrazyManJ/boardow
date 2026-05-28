package cz.mendelu.boardow_backend.domain.user.dto;

import cz.mendelu.boardow_backend.domain.user.UserAccount;
import lombok.Data;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;

@Data
public class UserInfo {
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private Optional<String> phoneNumber;
    private Optional<AddressInfo> address;

    public static UserInfo from(UserAccount user) {
        UserInfo userInfo = new UserInfo();
        userInfo.setUsername(user.getUsername());
        userInfo.setEmail(user.getEmail());
        userInfo.setFirstName(user.getFirstName());
        userInfo.setLastName(user.getLastName());
        userInfo.setPhoneNumber(Optional.ofNullable(user.getPhoneNumber()));
        if (user.getAddress() != null) {
            userInfo.setAddress(Optional.of(AddressInfo.from(user.getAddress())));
        } else {
            userInfo.setAddress(Optional.empty());
        }
        return userInfo;
    }

    public static UserInfo from(Jwt jwt) {
        UserInfo userInfo = new UserInfo();
        userInfo.setUsername(jwt.getSubject());
        userInfo.setEmail(jwt.getClaimAsString("email"));
        userInfo.setFirstName(jwt.getClaimAsString("given_name"));
        userInfo.setLastName(jwt.getClaimAsString("family_name"));
        userInfo.setPhoneNumber(Optional.empty());
        userInfo.setAddress(Optional.empty());
        return userInfo;
    }
}
