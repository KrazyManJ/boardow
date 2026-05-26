package cz.mendelu.boardow_backend.domain.user.dto;

import cz.mendelu.boardow_backend.domain.user.Address;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.NonNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddressInfo {
    private String street;
    private String city;
    private Integer zipCode;
    private Integer streetNumber;

    static public @NonNull AddressInfo from(Address address) {
        AddressInfo addressInfo = new AddressInfo();
        addressInfo.setStreet(address.getStreet());
        addressInfo.setCity(address.getCity());
        addressInfo.setZipCode(address.getZipCode());
        addressInfo.setStreetNumber(address.getStreetNumber());
        return addressInfo;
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
