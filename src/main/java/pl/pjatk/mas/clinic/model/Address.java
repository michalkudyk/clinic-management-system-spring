package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.*;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Address {

    @NotBlank
    @Size(max = 100)
    private String city;

    @NotBlank
    @Size(max = 100)
    private String street;

    @Min(1)
    private int buildingNumber;

    @Min(1)
    private Integer apartmentNumber;

    public Address(String city, String street, int buildingNumber) {
        this(city, street, buildingNumber, null);
    }

    public Address(String city, String street, int buildingNumber, Integer apartmentNumber) {
        this.city = validateText(city, "City");
        this.street = validateText(street, "Street");
        if(buildingNumber <= 0) {
            throw new IllegalArgumentException("Building number must be positive");
        }
        if(apartmentNumber != null && apartmentNumber <= 0) {
            throw new IllegalArgumentException("Apartment number must be positive");
        }
        this.buildingNumber = buildingNumber;
        this.apartmentNumber = apartmentNumber;
    }

    private static String validateText(String value, String fieldName) {
        String trimmedValue = Objects.requireNonNull(value, fieldName + " cannot be null").trim();
        if (trimmedValue.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty");
        }
        return trimmedValue;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Address address)) return false;
        return buildingNumber == address.buildingNumber &&
                Objects.equals(city, address.city) &&
                Objects.equals(street, address.street) &&
                Objects.equals(apartmentNumber, address.apartmentNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(city, street, buildingNumber, apartmentNumber);
    }

    @Override
    public String toString() {
        String apartment = apartmentNumber == null ? "" : "/" + apartmentNumber;
        return city + ", " + street + " " + buildingNumber + apartment;
    }
}
