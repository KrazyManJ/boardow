package cz.mendelu.boardow_backend.domain.user.dto;

import cz.mendelu.boardow_backend.domain.user.JwtUser;
import cz.mendelu.boardow_backend.domain.user.UserAccount;
import jakarta.annotation.Nullable;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;


@Data
@Builder
public class UserInfo {
    private String username;
    private String email;
    private Boolean isAdmin;
    @Nullable
    private String firstName;
    @Nullable
    private String lastName;
    @Nullable
    private String phoneNumber;
    @Nullable
    private AddressInfo address;

    public boolean personalDataFilled() {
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
