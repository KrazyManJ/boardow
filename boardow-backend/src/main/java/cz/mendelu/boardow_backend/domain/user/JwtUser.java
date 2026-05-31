package cz.mendelu.boardow_backend.domain.user;

import lombok.Data;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

@Data
public class JwtUser {
    private String keycloakId;
    private String username;
    private String email;
    private List<String> roles;

    public static JwtUser from(Jwt jwt) {
        JwtUser jwtUser = new JwtUser();
        jwtUser.setKeycloakId(jwt.getSubject());
        jwtUser.setUsername(jwt.getClaimAsString("preferred_username"));
        jwtUser.setEmail(jwt.getClaimAsString("email"));

        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");

        if (realmAccess != null && realmAccess.get("roles") instanceof List<?> roles) {
            jwtUser.setRoles(
                    roles.stream()
                            .filter(String.class::isInstance)
                            .map(String.class::cast)
                            .toList()
            );
        }

        return jwtUser;
    }

    public boolean isAdmin() {
        return roles.contains("admin");
    }

    public UserAccount toNewUserAccount() {
        UserAccount userAccount = new UserAccount();
        userAccount.setKeycloakId(keycloakId);
        userAccount.setUsername(username);
        userAccount.setEmail(email);
        return userAccount;
    }
}
