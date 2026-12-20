package pl.pjatk.mas.clinic.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.pjatk.mas.clinic.model.Staff;
import pl.pjatk.mas.clinic.repository.DoctorRepository;
import pl.pjatk.mas.clinic.repository.ReceptionistRepository;
import pl.pjatk.mas.clinic.repository.SupervisorRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class DemoAuthService {

    public static final String ROLE_RECEPTIONIST = "RECEPTIONIST";
    public static final String ROLE_DOCTOR = "DOCTOR";
    public static final String ROLE_SUPERVISOR = "SUPERVISOR";

    private final ReceptionistRepository receptionistRepository;
    private final DoctorRepository doctorRepository;
    private final SupervisorRepository supervisorRepository;

    public DemoAuthService(
        ReceptionistRepository receptionistRepository,
        DoctorRepository doctorRepository,
        SupervisorRepository supervisorRepository
    ) {
        this.receptionistRepository = receptionistRepository;
        this.doctorRepository = doctorRepository;
        this.supervisorRepository = supervisorRepository;
    }

    public List<String> getRoles() {
        return List.of(ROLE_RECEPTIONIST, ROLE_DOCTOR, ROLE_SUPERVISOR);
    }

    @Transactional(readOnly = true)
    public List<Staff> getStaffForRole(String role) {
        List<? extends Staff> staff = switch (Objects.requireNonNull(role, "Role cannot be null")) {
            case ROLE_RECEPTIONIST -> receptionistRepository.findAll();
            case ROLE_DOCTOR -> doctorRepository.findAll();
            case ROLE_SUPERVISOR -> supervisorRepository.findAll();
            default -> List.of();
        };
        return new ArrayList<>(staff);
    }

    public boolean authenticate(Staff staff, String password) {
        return staff != null
            && staff.getUser() != null
            && staff.getUser().hasPassword(password);
    }

    public String getRoleLabel(String role) {
        return switch (role) {
            case ROLE_RECEPTIONIST -> "Recepcjonista";
            case ROLE_DOCTOR -> "Lekarz";
            case ROLE_SUPERVISOR -> "Kierownik";
            default -> role;
        };
    }
}
