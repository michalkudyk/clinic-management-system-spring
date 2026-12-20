package pl.pjatk.mas.clinic.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;
import pl.pjatk.mas.clinic.model.Staff;
import pl.pjatk.mas.clinic.service.DemoAuthService;

import java.util.List;

import static pl.pjatk.mas.clinic.view.ViewSupport.LOGGED_ROLE_SESSION_ATTRIBUTE;
import static pl.pjatk.mas.clinic.view.ViewSupport.LOGGED_STAFF_SESSION_ATTRIBUTE;
import static pl.pjatk.mas.clinic.view.ViewSupport.showError;

@Route("")
public class HomeView extends VerticalLayout {

    private final DemoAuthService demoAuthService;
    private final ComboBox<String> roleField = new ComboBox<>("Typ pracownika");
    private final ComboBox<Staff> staffField = new ComboBox<>("Pracownik");
    private final PasswordField passwordField = new PasswordField("Hasło");

    public HomeView(DemoAuthService demoAuthService) {
        this.demoAuthService = demoAuthService;

        configurePage();
        configureFields();
        add(createLoginCard());
    }

    private void configurePage() {
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        setPadding(true);
        setSpacing(true);
        getStyle()
            .set("min-height", "100vh")
            .set("background", "#f8fafc");
    }

    private void configureFields() {
        roleField.setItems(demoAuthService.getRoles());
        roleField.setItemLabelGenerator(demoAuthService::getRoleLabel);
        roleField.setRequiredIndicatorVisible(true);
        roleField.setPlaceholder("Wybierz typ pracownika");
        roleField.addValueChangeListener(event -> refreshStaffOptions(event.getValue()));

        staffField.setRequiredIndicatorVisible(true);
        staffField.setPlaceholder("Najpierw wybierz typ pracownika");
        staffField.setItemLabelGenerator(staff -> staff.getName() + " " + staff.getSurname());

        passwordField.setRequiredIndicatorVisible(true);
        passwordField.setPlaceholder("Hasło demonstracyjne: demo");
    }

    private Div createLoginCard() {
        Image logo = new Image("/images/snake.png", "Logo przychodni");
        logo.setWidth("220px");
        logo.getStyle()
            .set("max-width", "30vw")
            .set("height", "auto")
            .set("object-fit", "contain")
            .set("margin-bottom", "1rem");

        H1 title = new H1("System zarządzania przychodnią");
        title.getStyle()
            .set("margin", "0")
            .set("text-align", "center");

        Paragraph subtitle = new Paragraph("Logowanie do panelu pracownika");
        subtitle.getStyle()
            .set("margin", "0 0 1.25rem 0")
            .set("color", "#475569")
            .set("font-size", "1.1rem")
            .set("text-align", "center");

        Button loginButton = new Button("Zaloguj", VaadinIcon.SIGN_IN.create(), event -> login());
        loginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginButton.setWidthFull();

        VerticalLayout cardContent = new VerticalLayout(
            logo,
            title,
            subtitle,
            roleField,
            staffField,
            passwordField,
            loginButton
        );
        cardContent.setAlignItems(FlexComponent.Alignment.CENTER);
        cardContent.setPadding(false);
        cardContent.setSpacing(true);

        roleField.setWidthFull();
        staffField.setWidthFull();
        passwordField.setWidthFull();

        Div card = new Div(cardContent);
        card.setWidth("420px");
        card.getStyle()
            .set("max-width", "92vw")
            .set("background", "#ffffff")
            .set("border", "1px solid #e2e8f0")
            .set("border-radius", "8px")
            .set("box-shadow", "0 12px 30px rgba(15, 23, 42, 0.12)")
            .set("padding", "2rem");
        return card;
    }

    private void refreshStaffOptions(String role) {
        staffField.clear();
        if (role == null) {
            staffField.setItems(List.of());
            staffField.setPlaceholder("Najpierw wybierz typ pracownika");
            return;
        }

        List<Staff> staff = demoAuthService.getStaffForRole(role);
        staffField.setItems(staff);
        staffField.setPlaceholder(staff.isEmpty() ? "Brak pracowników dla tej roli" : "Wybierz pracownika");
    }

    private void login() {
        String role = roleField.getValue();
        Staff staff = staffField.getValue();
        String password = passwordField.getValue();

        if (role == null || staff == null || password == null || password.isBlank()) {
            showError("Wybierz typ pracownika, pracownika i podaj hasło.");
            return;
        }

        if (!demoAuthService.authenticate(staff, password)) {
            showError("Nieprawidłowe hasło dla wybranego pracownika.");
            return;
        }

        VaadinSession.getCurrent().setAttribute(LOGGED_STAFF_SESSION_ATTRIBUTE, staff);
        VaadinSession.getCurrent().setAttribute(LOGGED_ROLE_SESSION_ATTRIBUTE, role);
        getUI().ifPresent(ui -> ui.navigate("dashboard"));
    }

}
