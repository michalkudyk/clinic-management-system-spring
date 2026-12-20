package pl.pjatk.mas.clinic.service;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RegisterPatientRequest(
    String name,
    String surname,
    LocalDate dateOfBirth,
    String email,
    String phoneNumber,
    String city,
    String street,
    Integer buildingNumber,
    Integer apartmentNumber,
    boolean privateInsurance,
    String publicInsuranceNumber,
    LocalDate publicInsuranceValidUntil,
    BigDecimal privateDiscountRate,
    boolean hasEmployeeDiscount
) {
}
