package cz.mendelu.boardow_backend.domain.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.annotation.security.PermitAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import cz.mendelu.boardow_backend.domain.user.ProfileUpdateRequest;

import java.util.Map;

@RestController
@Validated
@RequestMapping("/users")
public class UserAccountController {

    private static final Logger log = LoggerFactory.getLogger(UserAccountController.class);

    private final UserAccountService userAccountService;

    @Autowired
    public UserAccountController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @GetMapping("/me")
    public Map<String, Object> getUserInfo(@AuthenticationPrincipal Jwt jwt) {
        log.info("GET /users/me requested for subject={}", jwt == null ? "<no-jwt>" : jwt.getSubject());
        String username = jwt == null ? null : jwt.getClaimAsString("preferred_username");
        if (username != null) {
            return userAccountService.getProfile(username, jwt);
        }
        return Map.of();
    }

    @PutMapping("/me")
    public ResponseEntity<?> updateProfile(@AuthenticationPrincipal Jwt jwt, @RequestBody ProfileUpdateRequest body) {
        log.info("PUT /users/me requested for subject={}", jwt == null ? "<no-jwt>" : jwt.getSubject());
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null) return ResponseEntity.badRequest().body("No username in token");

        userAccountService.updateProfile(username, body);
        return ResponseEntity.ok().build();
    }
}

