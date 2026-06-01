package cz.mendelu.boardow_backend.domain.user;

import cz.mendelu.boardow_backend.domain.user.dto.UserAccountRequest;
import cz.mendelu.boardow_backend.domain.user.dto.UserInfo;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@Validated
@RequestMapping("/users")
public class UserAccountController {

    private final UserAccountService userAccountService;

    @Autowired
    public UserAccountController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @GetMapping("/me")
    public UserInfo getUserInfo(@AuthenticationPrincipal Jwt jwt) {
        return userAccountService.getProfile(JwtUser.from(jwt));
    }

    @PutMapping("/me")
    public UserInfo updateProfile(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UserAccountRequest body) {
        return userAccountService.updateProfile(JwtUser.from(jwt), body);
    }
}

