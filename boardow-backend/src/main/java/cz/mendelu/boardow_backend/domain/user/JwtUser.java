package cz.mendelu.boardow_backend.domain.user;

import lombok.Data;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.List;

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
        jwtUser.setKeycloakId(jwt.getClaimAsString("preferred_username"));
        jwtUser.setUsername(jwt.getSubject());
        jwtUser.setEmail(jwt.getClaimAsString("email"));
        jwtUser.setFirstName(jwt.getClaimAsString("given_name"));
        jwtUser.setLastName(jwt.getClaimAsString("family_name"));
        return jwtUser;
    }
}
