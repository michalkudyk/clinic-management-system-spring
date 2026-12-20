package pl.pjatk.mas.clinic.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import pl.pjatk.mas.clinic.model.Appointment;
import pl.pjatk.mas.clinic.model.Doctor;
import pl.pjatk.mas.clinic.model.Receptionist;
import pl.pjatk.mas.clinic.model.Staff;
import pl.pjatk.mas.clinic.model.Status;
import pl.pjatk.mas.clinic.service.AppointmentService;
import pl.pjatk.mas.clinic.service.DemoAuthService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static pl.pjatk.mas.clinic.view.ViewSupport.DATE_TIME_FORMATTER;
import static pl.pjatk.mas.clinic.view.ViewSupport.configureAppointmentGrid;
import static pl.pjatk.mas.clinic.view.ViewSupport.configurePageRoot;
import static pl.pjatk.mas.clinic.view.ViewSupport.createPageContainer;
import static pl.pjatk.mas.clinic.view.ViewSupport.createPageHeader;
import static pl.pjatk.mas.clinic.view.ViewSupport.createSection;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedRole;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedStaff;
import static pl.pjatk.mas.clinic.view.ViewSupport.showError;
import static pl.pjatk.mas.clinic.view.ViewSupport.showSuccess;

@Route("appointments/list")
public class AppointmentListView extends VerticalLayout implements BeforeEnterObserver {

    private final AppointmentService appointmentService;
    private final ComboBox<Doctor> doctorFilter = new ComboBox<>("Lekarz");
    private final ComboBox<Status> statusFilter = new ComboBox<>("Status");
    private final DatePicker dateFilter = new DatePicker("Data wizyty");
    private final Grid<Appointment> appointmentsGrid = new Grid<>(Appointment.class, false);

    private List<Appointment> appointments = List.of();

    public AppointmentListView(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;

        configureLayout();
        configureFilters();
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
            VaadinIcon.LIST,
            "Przeglądaj wizyty",
            "Lista zapisanych wizyt w systemie."
        );

        FormLayout filters = new FormLayout(doctorFilter, statusFilter, dateFilter, createClearFiltersButton());
        filters.setResponsiveSteps(
            new FormLayout.ResponsiveStep("0", 1),
            new FormLayout.ResponsiveStep("700px", 4)
        );

        Div gridSection = createSection("Wizyty", filters, appointmentsGrid);
        gridSection.setWidthFull();

        page.add(header, gridSection);
        add(page);
    }

    private void configureFilters() {
        doctorFilter.setPlaceholder("Wszyscy lekarze");
        doctorFilter.setItemLabelGenerator(ViewSupport::formatDoctorLabel);
        doctorFilter.addValueChangeListener(event -> refreshGrid());

        statusFilter.setPlaceholder("Dowolny status");
        statusFilter.setItems(Status.values());
        statusFilter.addValueChangeListener(event -> refreshGrid());

        dateFilter.setPlaceholder("Dowolna data");
        dateFilter.addValueChangeListener(event -> refreshGrid());
    }

    private void configureGrid() {
        configureAppointmentGrid(appointmentsGrid, true);
        appointmentsGrid.addComponentColumn(this::createActionsCell)
            .setHeader("Akcje")
            .setAutoWidth(true)
            .setFlexGrow(0);
    }

    private Component createActionsCell(Appointment appointment) {
        if (appointment.getStatus() != Status.SCHEDULED) {
            return new Span();
        }
        Button cancelButton = new Button("Anuluj", VaadinIcon.CLOSE_CIRCLE.create());
        cancelButton.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        cancelButton.addClickListener(event -> cancelAppointment(appointment));
        return cancelButton;
    }

    private void cancelAppointment(Appointment appointment) {
        try {
            appointmentService.cancelAppointment(appointment.getEntityId());
            showSuccess("Wizyta z dnia " + appointment.getDate().format(DATE_TIME_FORMATTER) + " została anulowana.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showError("Nie udało się anulować wizyty: " + exception.getMessage());
        }
        loadData();
    }

    private void loadData() {
        doctorFilter.setItems(appointmentService.getDoctors());
        appointments = appointmentService.getAllAppointments();
        refreshGrid();
    }

    private void refreshGrid() {
        Doctor selectedDoctor = doctorFilter.getValue();
        Status selectedStatus = statusFilter.getValue();
        LocalDate selectedDate = dateFilter.getValue();

        appointmentsGrid.setItems(appointments.stream()
            .filter(appointment -> selectedDoctor == null
                || appointment.getDoctor().getEntityId().equals(selectedDoctor.getEntityId()))
            .filter(appointment -> selectedStatus == null || appointment.getStatus() == selectedStatus)
            .filter(appointment -> selectedDate == null || appointment.getDate().toLocalDate().equals(selectedDate))
            .toList());
    }

    private Button createClearFiltersButton() {
        Button clearButton = new Button("Wyczyść filtry", VaadinIcon.ERASER.create());
        clearButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        clearButton.addClickListener(event -> {
            doctorFilter.clear();
            statusFilter.clear();
            dateFilter.clear();
            refreshGrid();
        });
        return clearButton;
    }

}
