package pl.pjatk.mas.clinic.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.server.VaadinSession;
import pl.pjatk.mas.clinic.model.Appointment;
import pl.pjatk.mas.clinic.model.Doctor;
import pl.pjatk.mas.clinic.model.Staff;
import pl.pjatk.mas.clinic.model.UserType;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

final class ViewSupport {

    static final String LOGGED_STAFF_SESSION_ATTRIBUTE = "loggedStaff";
    static final String LOGGED_ROLE_SESSION_ATTRIBUTE = "loggedRole";
    static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private ViewSupport() {
    }

    static void configurePageRoot(VerticalLayout view) {
        view.setSizeFull();
        view.setPadding(false);
        view.setSpacing(false);
        view.setAlignItems(FlexComponent.Alignment.CENTER);
        view.getStyle()
            .set("min-height", "100vh")
            .set("background", "#f8fafc");
    }

    static VerticalLayout createPageContainer(String maxWidth) {
        VerticalLayout page = new VerticalLayout();
        page.setWidthFull();
        page.setMaxWidth(maxWidth);
        page.setPadding(true);
        page.setSpacing(true);
        return page;
    }

    static HorizontalLayout createPageHeader(
        VaadinIcon iconType,
        String title,
        String subtitle,
        Component... details
    ) {
        HorizontalLayout titleRow = new HorizontalLayout(createHeaderIcon(iconType), new H1(title));
        titleRow.setAlignItems(FlexComponent.Alignment.CENTER);
        titleRow.setSpacing(true);
        titleRow.getElement().getStyle().set("gap", "0.75rem");
        titleRow.getComponentAt(1).getElement().getStyle().set("margin", "0");

        Paragraph subtitleText = new Paragraph(subtitle);
        subtitleText.getStyle()
            .set("margin", "0")
            .set("color", "#64748b");

        VerticalLayout headerText = new VerticalLayout(titleRow, subtitleText);
        headerText.add(details);
        headerText.setPadding(false);
        headerText.setSpacing(false);

        Button backButton = new Button("Powrót do panelu", VaadinIcon.HOME.create());
        backButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        backButton.addClickListener(event -> backButton.getUI().ifPresent(ui -> ui.navigate("dashboard")));

        HorizontalLayout header = new HorizontalLayout(headerText, backButton);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.START);
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        return header;
    }

    private static Icon createHeaderIcon(VaadinIcon iconType) {
        Icon icon = iconType.create();
        icon.setSize("32px");
        icon.setColor("#2563eb");
        return icon;
    }

    static Div createSection(String title, Component... content) {
        H2 sectionTitle = new H2(title);
        sectionTitle.getStyle()
            .set("font-size", "1.25rem")
            .set("margin", "0 0 1rem 0");

        Div section = new Div(sectionTitle);
        section.add(content);
        section.getStyle()
            .set("background", "#ffffff")
            .set("border", "1px solid #e2e8f0")
            .set("border-radius", "8px")
            .set("box-shadow", "0 1px 2px rgba(15, 23, 42, 0.06)")
            .set("padding", "1.25rem")
            .set("width", "100%");
        return section;
    }

    static void configureAppointmentGrid(Grid<Appointment> grid, boolean includeReceptionist) {
        grid.addColumn(appointment -> appointment.getDate().format(DATE_TIME_FORMATTER))
            .setHeader("Termin")
            .setAutoWidth(true);
        grid.addColumn(appointment -> fullName(appointment.getPatient()))
            .setHeader("Pacjent")
            .setAutoWidth(true);
        grid.addColumn(appointment -> formatDoctorLabel(appointment.getDoctor()))
            .setHeader("Lekarz")
            .setAutoWidth(true);

        if (includeReceptionist) {
            grid.addColumn(appointment -> fullName(appointment.getReceptionist()))
                .setHeader("Recepcjonista")
                .setAutoWidth(true);
        }

        grid.addColumn(Appointment::getStatus)
            .setHeader("Status")
            .setAutoWidth(true);
        grid.addColumn(appointment -> appointment.getDescription() == null ? "" : appointment.getDescription())
            .setHeader("Opis")
            .setFlexGrow(1);

        grid.setWidthFull();
        grid.setAllRowsVisible(true);
    }

    static String fullName(UserType userType) {
        return userType.getName() + " " + userType.getSurname();
    }

    static String formatDoctorLabel(Doctor doctor) {
        return doctor.getName() + " " + doctor.getSurname() + " (" + doctor.getMedicalLicenseNumber() + ")";
    }

    static Optional<Staff> getLoggedStaff() {
        VaadinSession session = VaadinSession.getCurrent();
        return session == null
            ? Optional.empty()
            : Optional.ofNullable((Staff) session.getAttribute(LOGGED_STAFF_SESSION_ATTRIBUTE));
    }

    static Optional<String> getLoggedRole() {
        VaadinSession session = VaadinSession.getCurrent();
        return session == null
            ? Optional.empty()
            : Optional.ofNullable((String) session.getAttribute(LOGGED_ROLE_SESSION_ATTRIBUTE));
    }

    static void showSuccess(String message) {
        Notification notification = Notification.show(message, 4000, Notification.Position.TOP_CENTER);
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    static void showInfo(String message) {
        Notification.show(message, 3500, Notification.Position.TOP_CENTER);
    }

    static void showError(String message) {
        Notification notification = Notification.show(message, 5000, Notification.Position.TOP_CENTER);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
