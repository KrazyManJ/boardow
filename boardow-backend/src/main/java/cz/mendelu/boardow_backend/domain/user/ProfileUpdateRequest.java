package cz.mendelu.boardow_backend.domain.user;

import lombok.Data;

@Data
public class ProfileUpdateRequest {
    private String firstName;
    private String lastName;
    private String phone;
    private AddressDto address;

    @Data
    public static class AddressDto {
        private String street;
        private String buildingNo;
        private String city;
        private String zip;
    }
}
