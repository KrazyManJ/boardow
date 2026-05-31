package cz.mendelu.boardow_backend.domain.user;

import org.springframework.data.repository.ListCrudRepository;

import java.util.Optional;


public interface AddressRepository extends ListCrudRepository<Address, Long> {
    Optional<Address> getAddressByCityAndStreetAndZipCodeAndStreetNumber(String city, String street, Integer zipCode, Integer streetNumber);
}

