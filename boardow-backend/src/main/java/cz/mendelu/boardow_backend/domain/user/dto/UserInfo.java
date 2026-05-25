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
    private String phoneNumber;
    private Optional<AddressInfo> address;

    public static UserInfo from(UserAccount user) {
        UserInfo userInfo = new UserInfo();
        userInfo.setUsername(user.getUsername());
        userInfo.setEmail(user.getEmail());
        userInfo.setFirstName(user.getFirstName());
        userInfo.setLastName(user.getLastName());
        userInfo.setPhoneNumber(user.getPhoneNumber());
        userInfo.setAddress(Optional.of(AddressInfo.from(user.getAddress())));
        return userInfo;
    }

    public static UserInfo from(Jwt jwt) {
        UserInfo userInfo = new UserInfo();
        userInfo.setUsername(jwt.getSubject());
        userInfo.setEmail(jwt.getClaimAsString("email"));
        userInfo.setFirstName(jwt.getClaimAsString("given_name"));
        userInfo.setLastName(jwt.getClaimAsString("family_name"));
        return userInfo;
    }
}
