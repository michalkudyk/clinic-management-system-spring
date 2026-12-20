package pl.pjatk.mas.clinic.service;

import java.time.LocalDate;

/**
 * Read-only projection used by the patient list view. Built inside a transaction,
 * so the view never touches lazy JPA associations.
 */
public record PatientSummary(
    Long id,
    String fullName,
    String email,
    boolean privateInsurance,
    LocalDate registrationDate,
    long appointmentCount
) {

    public boolean registered() {
        return registrationDate != null;
    }
}
