package cz.mendelu.boardow_backend.domain.user;

import cz.mendelu.boardow_backend.domain.user.dto.UserInfo;
import lombok.Data;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Optional;

@Data
public class JwtUser {
    private String keycloakId;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private List<String> roles;

    public static JwtUser from(Jwt jwt) {
        JwtUser jwtUser = new JwtUser();
        jwtUser.setKeycloakId(jwt.getSubject());
        jwtUser.setUsername(jwt.getClaimAsString("preferred_username"));
        jwtUser.setEmail(jwt.getClaimAsString("email"));
        jwtUser.setFirstName(jwt.getClaimAsString("given_name"));
        jwtUser.setLastName(jwt.getClaimAsString("family_name"));
        return jwtUser;
    }

    public UserInfo toUserInfo() {
        UserInfo userInfo = new UserInfo();
        userInfo.setUsername(username);
        userInfo.setEmail(email);
        userInfo.setFirstName(firstName);
        userInfo.setLastName(lastName);
        userInfo.setPhoneNumber(Optional.empty());
        userInfo.setAddress(Optional.empty());
        return userInfo;
    }
}
