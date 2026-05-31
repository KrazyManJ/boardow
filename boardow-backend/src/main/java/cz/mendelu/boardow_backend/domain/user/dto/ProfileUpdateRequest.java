package cz.mendelu.boardow_backend.domain.user.dto;

import cz.mendelu.boardow_backend.domain.user.Address;
import cz.mendelu.boardow_backend.domain.user.UserAccount;
import lombok.Data;

import java.util.Optional;
import java.util.function.Function;

@Data
public class ProfileUpdateRequest {
    private String firstName;
    private String lastName;
    private String phoneNumber;
    private AddressInfo address;

    public void updateAccountFromThis(UserAccount userAccount, Function<AddressInfo, Optional<Address>> addressFunction) {
        userAccount.setFirstName(firstName);
        userAccount.setLastName(lastName);
        userAccount.setPhoneNumber(phoneNumber);
        userAccount.setAddress(addressFunction.apply(address).orElseGet(address::toAddress));
    }
}
