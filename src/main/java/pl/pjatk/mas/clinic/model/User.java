package pl.pjatk.mas.clinic.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    private static final String PHONE_NUMBER_PATTERN = "\\+?[0-9]{9,15}";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Transient
    private long temporaryId;

    @NotBlank
    @Size(min = 2, max = 100)
    private String name;

    @NotBlank
    @Size(min = 2, max = 100)
    private String surname;

    @Past
    private LocalDate dateOfBirth;

    @NotBlank
    @Email
    private String email;

    @Size(max = 100)
    private String password;

    @Embedded
    private Address address;

    @ElementCollection
    @CollectionTable(name = "user_phone_numbers", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "phone_number", nullable = false)
    private Set<@Pattern(regexp = PHONE_NUMBER_PATTERN) String> phoneNumbers = new HashSet<>();

    @OneToOne(mappedBy = "user")
    private Patient patientRole;

    @OneToOne(mappedBy = "user")
    private Staff staffRole;

    private static long currentId = 0;

    public User(
        String name,
        String surname,
        LocalDate dateOfBirth,
        String email,
        Address address
    ) {
        this.name = validateText(name, "Name");
        this.surname = validateText(surname, "Surname");
        this.dateOfBirth = Objects.requireNonNull(dateOfBirth);
        this.email = validateText(email, "Email");
        this.address = Objects.requireNonNull(address);

        this.temporaryId = currentId++;
    }

    void addUserType(UserType userType) {
        Objects.requireNonNull(userType, "User type cannot be null");
        if(userType.getUser() != this) {
            throw new IllegalArgumentException("User type belongs to another user");
        }
        UserRole kind = userType.getUserRole();
        if(hasUserType(kind)) {
            throw new IllegalStateException("User already has type: " + kind);
        }
        switch (kind) {
            case PATIENT -> patientRole = requirePatientRole(userType);
            case STAFF -> staffRole = requireStaffRole(userType);
        }
    }

    public boolean hasUserType(UserRole userTypeKind) {
        return switch (Objects.requireNonNull(userTypeKind, "User type kind cannot be null")) {
            case PATIENT -> patientRole != null;
            case STAFF -> staffRole != null;
        };
    }

    public Optional<Patient> getPatientRole() {
        return Optional.ofNullable(patientRole);
    }

    public Optional<Staff> getStaffRole() {
        return Optional.ofNullable(staffRole);
    }

    public int getAge() {
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public long getId() {
        return id == null ? temporaryId : id;
    }

    public Set<String> getPhoneNumbers() {
        return Collections.unmodifiableSet(phoneNumbers);
    }

    public void addPhoneNumber(String phoneNumber) {
        phoneNumbers.add(validatePhoneNumber(phoneNumber));
    }

    public void removePhoneNumber(String phoneNumber) {
        if (phoneNumber != null) {
            phoneNumbers.remove(phoneNumber.trim());
        }
    }

    public void setAddress(Address address) {
        this.address = Objects.requireNonNull(address);
    }

    public void setEmail(String email) {
        this.email = validateText(email, "Email");
    }

    public void setPassword(String password) {
        this.password = validateText(password, "Password");
    }

    public boolean hasPassword(String password) {
        return Objects.equals(this.password, password);
    }

    private static String validateText(String value, String fieldName) {
        String trimmedValue = Objects.requireNonNull(value, fieldName + " cannot be null").trim();
        if (trimmedValue.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty");
        }
        return trimmedValue;
    }

    private static String validatePhoneNumber(String phoneNumber) {
        String trimmedNumber = validateText(phoneNumber, "Phone number");
        if (!trimmedNumber.matches(PHONE_NUMBER_PATTERN)) {
            throw new IllegalArgumentException("Phone number must contain 9 to 15 digits and may start with +");
        }
        return trimmedNumber;
    }

    private static Patient requirePatientRole(UserType userType) {
        if (!(userType instanceof Patient patient)) {
            throw new IllegalArgumentException("Patient user type must be a Patient instance");
        }
        return patient;
    }

    private static Staff requireStaffRole(UserType userType) {
        if (!(userType instanceof Staff staff)) {
            throw new IllegalArgumentException("Staff user type must be a Staff instance");
        }
        return staff;
    }

   @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }

        if (!(o instanceof User user)) {
            return false;
        }

        return id != null && Objects.equals(id, user.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
