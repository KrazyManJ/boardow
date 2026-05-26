package cz.mendelu.boardow_backend.domain.user.dto;

import lombok.Data;

@Data
public class ProfileUpdateRequest {
    private String email;
    private String firstName;
    private String lastName;
    private String phoneNumber;
    private AddressInfo address;
}
