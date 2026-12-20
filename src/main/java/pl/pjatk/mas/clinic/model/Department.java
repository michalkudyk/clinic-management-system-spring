package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, unique = true)
    private String name;

    @Pattern(regexp = "\\+?[0-9]{7,15}")
    private String contactNumber;

    @OneToMany(mappedBy = "department", fetch = FetchType.LAZY)
    private Set<Staff> staffMembers = new LinkedHashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supervisor_id")
    private Staff supervisor;

    public Department(String name, String contactNumber) {
        this.name = validateName(name);
        this.contactNumber = normalizeContactNumber(contactNumber);
    }

    public void addStaff(Staff staff) {
        Staff member = Objects.requireNonNull(staff, "Staff cannot be null");
        if (staffMembers.add(member)) {
            Department previousDepartment = member.getDepartment();
            if (previousDepartment != null && previousDepartment != this) {
                previousDepartment.removeStaff(member);
            }
            member.assignDepartment(this);
        }
    }

    public void removeStaff(Staff staff) {
        if (staff == null) {
            return;
        }
        if (staffMembers.remove(staff)) {
            if (supervisor == staff) {
                supervisor = null;
            }
            staff.assignDepartment(null);
        }
    }

    public void assignSupervisor(Staff supervisor) {
        Staff newSupervisor = Objects.requireNonNull(supervisor, "Supervisor cannot be null");
        if (!(newSupervisor instanceof SupervisorRole)) {
            throw new IllegalArgumentException("Department supervisor must implement SupervisorRole");
        }
        addStaff(newSupervisor);
        this.supervisor = newSupervisor;
    }

    public void clearSupervisor() {
        this.supervisor = null;
    }

    public Set<Staff> getStaffMembers() {
        return Collections.unmodifiableSet(staffMembers);
    }

    private static String validateName(String name) {
        String trimmedName = Objects.requireNonNull(name, "Department name cannot be null").trim();
        if (trimmedName.isEmpty()) {
            throw new IllegalArgumentException("Department name cannot be empty");
        }
        return trimmedName;
    }

    private static String normalizeContactNumber(String contactNumber) {
        if (contactNumber == null) {
            return null;
        }
        String trimmedNumber = contactNumber.trim();
        return trimmedNumber.isEmpty() ? null : trimmedNumber;
    }
}
