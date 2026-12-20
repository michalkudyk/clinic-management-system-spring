package pl.pjatk.mas.clinic.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import pl.pjatk.mas.clinic.model.Appointment;
import pl.pjatk.mas.clinic.model.Doctor;
import pl.pjatk.mas.clinic.model.Patient;
import pl.pjatk.mas.clinic.model.Receptionist;
import pl.pjatk.mas.clinic.model.Staff;
import pl.pjatk.mas.clinic.service.AppointmentService;
import pl.pjatk.mas.clinic.service.DemoAuthService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import static pl.pjatk.mas.clinic.view.ViewSupport.DATE_TIME_FORMATTER;
import static pl.pjatk.mas.clinic.view.ViewSupport.configureAppointmentGrid;
import static pl.pjatk.mas.clinic.view.ViewSupport.configurePageRoot;
import static pl.pjatk.mas.clinic.view.ViewSupport.createPageContainer;
import static pl.pjatk.mas.clinic.view.ViewSupport.createPageHeader;
import static pl.pjatk.mas.clinic.view.ViewSupport.createSection;
import static pl.pjatk.mas.clinic.view.ViewSupport.fullName;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedRole;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedStaff;
import static pl.pjatk.mas.clinic.view.ViewSupport.showError;
import static pl.pjatk.mas.clinic.view.ViewSupport.showInfo;
import static pl.pjatk.mas.clinic.view.ViewSupport.showSuccess;

@Route("appointments")
public class AppointmentView extends VerticalLayout implements BeforeEnterObserver {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final AppointmentService appointmentService;

    private final ComboBox<Patient> patientField = new ComboBox<>("Pacjent");
    private final ComboBox<Doctor> doctorField = new ComboBox<>("Lekarz");
    private final DatePicker dateField = new DatePicker("Data wizyty");
    private final ComboBox<LocalTime> timeField = new ComboBox<>("Godzina wizyty");
    private final TextArea descriptionField = new TextArea("Opis");
    private final Grid<Appointment> appointmentsGrid = new Grid<>(Appointment.class, false);

    public AppointmentView(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;

        configureLayout();
        configureFormFields();
        configureGrid();
        loadInitialData();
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
            showError("Tworzenie wizyty jest dostępne tylko dla pracownika recepcji.");
            event.forwardTo(DashboardView.class);
        }
    }

    private void configureLayout() {
        configurePageRoot(this);
        VerticalLayout page = createPageContainer("1180px");
        Paragraph receptionistInfo = new Paragraph(formatLoggedReceptionistInfo());
        receptionistInfo.getStyle()
            .set("margin", "0.35rem 0 0 0")
            .set("color", "#334155")
            .set("font-weight", "600");

        HorizontalLayout header = createPageHeader(
            VaadinIcon.CALENDAR,
            "Stwórz wizytę",
            "Utwórz termin wizyty i sprawdź plan wybranego lekarza.",
            receptionistInfo
        );

        Button createButton = new Button("Utwórz wizytę", VaadinIcon.PLUS.create(), event -> createAppointment());
        createButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button clearButton = new Button("Anuluj", VaadinIcon.ERASER.create(), event -> clearForm());
        HorizontalLayout actions = new HorizontalLayout(createButton, clearButton);
        actions.setSpacing(true);

        FormLayout form = new FormLayout(
            patientField,
            doctorField,
            dateField,
            timeField,
            descriptionField
        );
        form.setResponsiveSteps(
            new FormLayout.ResponsiveStep("0", 1),
            new FormLayout.ResponsiveStep("700px", 2),
            new FormLayout.ResponsiveStep("1000px", 3)
        );
        form.setColspan(descriptionField, 3);

        Div formSection = createSection("Dane wizyty", form, actions);
        formSection.setMaxWidth("980px");

        Div gridSection = createSection("Wizyty wybranego lekarza", appointmentsGrid);
        gridSection.setWidthFull();

        page.add(header, formSection, gridSection);
        add(page);
    }

    private void configureFormFields() {
        patientField.setRequiredIndicatorVisible(true);
        doctorField.setRequiredIndicatorVisible(true);
        dateField.setRequiredIndicatorVisible(true);
        timeField.setRequiredIndicatorVisible(true);

        patientField.setItemLabelGenerator(patient -> patient.getName() + " " + patient.getSurname());
        doctorField.setItemLabelGenerator(ViewSupport::formatDoctorLabel);
        timeField.setItemLabelGenerator(time -> time.format(TIME_FORMATTER));

        patientField.setPlaceholder("Wybierz pacjenta");
        doctorField.setPlaceholder("Wybierz lekarza");
        timeField.setPlaceholder("Najpierw wybierz lekarza i datę");
        descriptionField.setPlaceholder("Opcjonalny opis wizyty");

        dateField.setMin(LocalDate.now());
        descriptionField.setMaxLength(1000);
        descriptionField.setWidthFull();
        descriptionField.setMaxHeight("150px");
        timeField.setAllowCustomValue(false);

        doctorField.addValueChangeListener(event -> {
            refreshAvailableHours();
            refreshAppointmentsGrid();
        });
        dateField.addValueChangeListener(event -> refreshAvailableHours());
    }

    private void configureGrid() {
        configureAppointmentGrid(appointmentsGrid, false);
    }

    private void loadInitialData() {
        patientField.setItems(appointmentService.getPatients());
        doctorField.setItems(appointmentService.getDoctors());
        refreshAppointmentsGrid();
    }

    private void refreshAvailableHours() {
        timeField.clear();

        Doctor doctor = doctorField.getValue();
        LocalDate date = dateField.getValue();
        if (doctor == null || date == null) {
            timeField.setItems(List.of());
            timeField.setPlaceholder("Najpierw wybierz lekarza i datę");
            return;
        }

        try {
            List<LocalTime> availableHours = appointmentService.findAvailableHours(doctor.getEntityId(), date);
            timeField.setItems(availableHours);
            timeField.setPlaceholder(availableHours.isEmpty() ? "Brak dostępnych godzin" : "Wybierz godzinę");
            if (availableHours.isEmpty()) {
                showInfo("Brak dostępnych godzin dla wybranego lekarza i daty.");
            }
        } catch (RuntimeException exception) {
            timeField.setItems(List.of());
            timeField.setPlaceholder("Brak dostępnych godzin");
            showError(exception.getMessage());
        }
    }

    private void refreshAppointmentsGrid() {
        Doctor doctor = doctorField.getValue();
        if (doctor == null) {
            appointmentsGrid.setItems(List.of());
            return;
        }

        appointmentsGrid.setItems(appointmentService.getAppointmentsForDoctorThroughAssociation(doctor.getEntityId()));
    }

    private void createAppointment() {
        Patient patient = patientField.getValue();
        Doctor doctor = doctorField.getValue();
        Receptionist receptionist = getLoggedReceptionist();
        LocalDate date = dateField.getValue();
        LocalTime time = timeField.getValue();

        if (patient == null || doctor == null || date == null || time == null) {
            showError("Wybierz pacjenta, lekarza, datę i godzinę wizyty.");
            return;
        }

        if (receptionist == null) {
            showError("Brak zalogowanego pracownika recepcji.");
            return;
        }

        try {
            Appointment appointment = appointmentService.scheduleAppointment(
                patient.getEntityId(),
                doctor.getEntityId(),
                receptionist.getEntityId(),
                date,
                time,
                descriptionField.getValue()
            );
            showSuccess("Utworzono wizytę na " + appointment.getDate().format(DATE_TIME_FORMATTER) + ".");
            patientField.clear();
            timeField.clear();
            descriptionField.clear();
            refreshAvailableHours();
            refreshAppointmentsGrid();
        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    private void clearForm() {
        patientField.clear();
        doctorField.clear();
        dateField.clear();
        timeField.clear();
        descriptionField.clear();
        timeField.setItems(List.of());
        appointmentsGrid.setItems(List.of());
    }

    private static String formatLoggedReceptionistInfo() {
        Receptionist receptionist = getLoggedReceptionist();
        if (receptionist == null) {
            return "Zalogowany pracownik recepcji: brak";
        }
        return "Zalogowany pracownik recepcji: " + fullName(receptionist);
    }

    private static Receptionist getLoggedReceptionist() {
        return getLoggedStaff()
            .filter(Receptionist.class::isInstance)
            .map(Receptionist.class::cast)
            .orElse(null);
    }
}
