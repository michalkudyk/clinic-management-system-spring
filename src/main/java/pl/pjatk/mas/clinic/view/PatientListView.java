package pl.pjatk.mas.clinic.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import pl.pjatk.mas.clinic.model.Receptionist;
import pl.pjatk.mas.clinic.model.Staff;
import pl.pjatk.mas.clinic.service.DemoAuthService;
import pl.pjatk.mas.clinic.service.PatientService;
import pl.pjatk.mas.clinic.service.PatientSummary;

import java.util.Optional;

import static pl.pjatk.mas.clinic.view.ViewSupport.configurePageRoot;
import static pl.pjatk.mas.clinic.view.ViewSupport.createPageContainer;
import static pl.pjatk.mas.clinic.view.ViewSupport.createPageHeader;
import static pl.pjatk.mas.clinic.view.ViewSupport.createSection;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedRole;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedStaff;

@Route("patients")
public class PatientListView extends VerticalLayout implements BeforeEnterObserver {

    private final PatientService patientService;
    private final Grid<PatientSummary> patientsGrid = new Grid<>(PatientSummary.class, false);

    public PatientListView(PatientService patientService) {
        this.patientService = patientService;

        configureLayout();
        configureGrid();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<Staff> loggedStaff = getLoggedStaff();
        Optional<String> loggedRole = getLoggedRole();
        if (loggedStaff.isEmpty() || loggedRole.isEmpty()) {
            event.forwardTo(HomeView.class);
            return;
        }

        if (!DemoAuthService.ROLE_RECEPTIONIST.equals(loggedRole.get())
            || !(loggedStaff.get() instanceof Receptionist)
        ) {
            event.forwardTo(DashboardView.class);
            return;
        }

        loadData();
    }

    private void configureLayout() {
        configurePageRoot(this);
        VerticalLayout page = createPageContainer("1180px");

        HorizontalLayout header = createPageHeader(
            VaadinIcon.USERS,
            "Lista pacjentów",
            "Pacjenci zapisani w systemie wraz z ubezpieczeniem i statusem rejestracji."
        );

        Div gridSection = createSection("Pacjenci", patientsGrid);
        gridSection.setWidthFull();

        page.add(header, gridSection);
        add(page);
    }

    private void configureGrid() {
        patientsGrid.addColumn(PatientSummary::fullName)
            .setHeader("Imię i nazwisko")
            .setAutoWidth(true)
            .setSortable(true);
        patientsGrid.addColumn(PatientSummary::email)
            .setHeader("E-mail")
            .setAutoWidth(true);
        patientsGrid.addColumn(summary -> summary.privateInsurance() ? "Prywatne" : "Publiczne")
            .setHeader("Ubezpieczenie")
            .setAutoWidth(true);
        patientsGrid.addColumn(summary -> summary.registered()
                ? "Zarejestrowany (" + summary.registrationDate() + ")"
                : "Niezarejestrowany")
            .setHeader("Status rejestracji")
            .setAutoWidth(true);
        patientsGrid.addColumn(PatientSummary::appointmentCount)
            .setHeader("Liczba wizyt")
            .setAutoWidth(true)
            .setFlexGrow(0);

        patientsGrid.setWidthFull();
        patientsGrid.setAllRowsVisible(true);
    }

    private void loadData() {
        patientsGrid.setItems(patientService.getPatientSummaries());
    }
}
