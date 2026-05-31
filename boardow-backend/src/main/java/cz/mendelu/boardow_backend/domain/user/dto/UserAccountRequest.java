package cz.mendelu.boardow_backend.domain.user.dto;

import cz.mendelu.boardow_backend.domain.user.Address;
import cz.mendelu.boardow_backend.domain.user.UserAccount;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import java.util.function.Function;

@Data
@Builder
@AllArgsConstructor
public class UserAccountRequest {
    @NotBlank
    @Length(min = 2, max = 20)
    private String firstName;
    @NotBlank
    @Length(min = 2, max = 20)
    private String lastName;
    @NotBlank
    @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$", message = "Phone number must be in E.164 format")
    private String phoneNumber;
    @NotNull
    private AddressInfo address;

    public void updateAccountFromThis(UserAccount userAccount, Function<AddressInfo, Address> databaseAddressProvider) {
        userAccount.setFirstName(firstName);
        userAccount.setLastName(lastName);
        userAccount.setPhoneNumber(phoneNumber);
        userAccount.setAddress(databaseAddressProvider.apply(address));
    }
}
