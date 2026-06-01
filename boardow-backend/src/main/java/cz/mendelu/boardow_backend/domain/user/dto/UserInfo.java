package cz.mendelu.boardow_backend.domain.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import cz.mendelu.boardow_backend.domain.user.JwtUser;
import cz.mendelu.boardow_backend.domain.user.UserAccount;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;


@Data
@Builder
public class UserInfo {
    @NotNull private String username;
    @NotNull private String email;
    @NotNull private Boolean isAdmin;

    @Schema(nullable = true)
    private String firstName;
    @Schema(nullable = true)
    private String lastName;
    @Schema(nullable = true)
    private String phoneNumber;
    @Schema(nullable = true)
    private AddressInfo address;

    @JsonProperty
    @NotNull
    boolean personalDataFilled() {
        return firstName != null && lastName != null && phoneNumber != null && address != null;
    }

    public static UserInfo fromCombinationOf(JwtUser tokenUser, @NonNull UserAccount dbUser) {
        return UserInfo.builder()
                .username(tokenUser.getUsername())
                .email(tokenUser.getEmail())
                .isAdmin(tokenUser.isAdmin())
                .firstName(dbUser.getFirstName())
                .lastName(dbUser.getLastName())
                .phoneNumber(dbUser.getPhoneNumber())
                .address(dbUser.getAddress() != null ? AddressInfo.from(dbUser.getAddress()) : null)
                .build();
    }

    public static UserInfo from(JwtUser tokenUser) {
        return UserInfo.builder()
                .username(tokenUser.getUsername())
                .email(tokenUser.getEmail())
                .isAdmin(tokenUser.isAdmin())
                .build();
    }
}
