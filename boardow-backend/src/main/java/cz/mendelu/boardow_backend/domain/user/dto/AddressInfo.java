package cz.mendelu.boardow_backend.domain.user.dto;

import cz.mendelu.boardow_backend.domain.user.Address;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.NonNull;

@Data
@AllArgsConstructor
@Builder
public class AddressInfo {
    @NotBlank
    @Size(min = 1, max = 255)
    private String street;
    @NotBlank
    @Size(min = 1, max = 255)
    private String city;
    @NotBlank
    @Pattern(regexp = "^\\d{5}\\s\\(\\d{3}\\s\\d{2}\\)$")
    private String zipCode;
    private Integer streetNumber;

    static public @NonNull AddressInfo from(Address address) {
        return AddressInfo.builder()
                .street(address.getStreet())
                .city(address.getCity())
                .zipCode(address.getZipCode())
                .streetNumber(address.getStreetNumber())
                .build();
    }

    public Address toAddress() {
        Address address = new Address();
        address.setStreet(street);
        address.setCity(city);
        address.setZipCode(zipCode);
        address.setStreetNumber(streetNumber);
        return address;
    }
}
