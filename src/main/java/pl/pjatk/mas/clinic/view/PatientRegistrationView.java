package pl.pjatk.mas.clinic.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import pl.pjatk.mas.clinic.model.PatientRegistration;
import pl.pjatk.mas.clinic.model.Receptionist;
import pl.pjatk.mas.clinic.model.Staff;
import pl.pjatk.mas.clinic.service.DemoAuthService;
import pl.pjatk.mas.clinic.service.PatientService;
import pl.pjatk.mas.clinic.service.RegisterPatientRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static pl.pjatk.mas.clinic.view.ViewSupport.configurePageRoot;
import static pl.pjatk.mas.clinic.view.ViewSupport.createPageContainer;
import static pl.pjatk.mas.clinic.view.ViewSupport.createPageHeader;
import static pl.pjatk.mas.clinic.view.ViewSupport.createSection;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedRole;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedStaff;
import static pl.pjatk.mas.clinic.view.ViewSupport.showError;
import static pl.pjatk.mas.clinic.view.ViewSupport.showSuccess;

@Route("patients/register")
public class PatientRegistrationView extends VerticalLayout implements BeforeEnterObserver {

    private static final String INSURANCE_PUBLIC = "Publiczne (NFZ)";
    private static final String INSURANCE_PRIVATE = "Prywatne";

    private final PatientService patientService;

    private final TextField nameField = new TextField("Imię");
    private final TextField surnameField = new TextField("Nazwisko");
    private final DatePicker dateOfBirthField = new DatePicker("Data urodzenia");
    private final EmailField emailField = new EmailField("E-mail");
    private final TextField phoneField = new TextField("Telefon (opcjonalnie)");

    private final TextField cityField = new TextField("Miasto");
    private final TextField streetField = new TextField("Ulica");
    private final IntegerField buildingNumberField = new IntegerField("Numer budynku");
    private final IntegerField apartmentNumberField = new IntegerField("Numer mieszkania (opcjonalnie)");

    private final ComboBox<String> insuranceTypeField = new ComboBox<>("Typ ubezpieczenia");
    private final TextField publicInsuranceNumberField = new TextField("Numer ubezpieczenia");
    private final DatePicker publicInsuranceValidUntilField = new DatePicker("Ważne do");
    private final BigDecimalField privateDiscountRateField = new BigDecimalField("Zniżka prywatna (0.00 - 1.00)");
    private final Checkbox employeeDiscountField = new Checkbox("Zniżka pracownicza");

    private Receptionist loggedReceptionist;

    public PatientRegistrationView(PatientService patientService) {
        this.patientService = patientService;

        configureFields();
        configureLayout();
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
            || !(loggedStaff.get() instanceof Receptionist receptionist)
        ) {
            event.forwardTo(DashboardView.class);
            return;
        }

        this.loggedReceptionist = receptionist;
    }

    private void configureFields() {
        nameField.setRequiredIndicatorVisible(true);
        surnameField.setRequiredIndicatorVisible(true);
        dateOfBirthField.setRequiredIndicatorVisible(true);
        dateOfBirthField.setMax(LocalDate.now().minusDays(1));
        emailField.setRequiredIndicatorVisible(true);
        phoneField.setPlaceholder("+48900111222");

        cityField.setRequiredIndicatorVisible(true);
        streetField.setRequiredIndicatorVisible(true);
        buildingNumberField.setRequiredIndicatorVisible(true);
        buildingNumberField.setMin(1);
        apartmentNumberField.setMin(1);

        insuranceTypeField.setItems(INSURANCE_PUBLIC, INSURANCE_PRIVATE);
        insuranceTypeField.setValue(INSURANCE_PUBLIC);
        insuranceTypeField.setRequiredIndicatorVisible(true);
        insuranceTypeField.addValueChangeListener(event -> updateInsuranceFieldsVisibility());

        publicInsuranceNumberField.setRequiredIndicatorVisible(true);
        publicInsuranceNumberField.setPlaceholder("NFZ-2026-001");
        publicInsuranceValidUntilField.setRequiredIndicatorVisible(true);
        publicInsuranceValidUntilField.setMin(LocalDate.now());
        publicInsuranceValidUntilField.setValue(LocalDate.now().plusYears(1));

        privateDiscountRateField.setValue(BigDecimal.ZERO);
        privateDiscountRateField.setPlaceholder("0.15");

        updateInsuranceFieldsVisibility();
    }

    private void configureLayout() {
        configurePageRoot(this);
        VerticalLayout page = createPageContainer("980px");

        HorizontalLayout header = createPageHeader(
            VaadinIcon.USER_CARD,
            "Zarejestruj pacjenta",
            "Utwórz kartotekę nowego pacjenta oraz przypisz rodzaj ubezpieczenia."
        );

        FormLayout personalForm = new FormLayout(
            nameField,
            surnameField,
            dateOfBirthField,
            emailField,
            phoneField
        );
        personalForm.setResponsiveSteps(
            new FormLayout.ResponsiveStep("0", 1),
            new FormLayout.ResponsiveStep("650px", 2)
        );

        FormLayout addressForm = new FormLayout(
            cityField,
            streetField,
            buildingNumberField,
            apartmentNumberField
        );
        addressForm.setResponsiveSteps(
            new FormLayout.ResponsiveStep("0", 1),
            new FormLayout.ResponsiveStep("650px", 2)
        );

        FormLayout insuranceForm = new FormLayout(
            insuranceTypeField,
            publicInsuranceNumberField,
            publicInsuranceValidUntilField,
            privateDiscountRateField,
            employeeDiscountField
        );
        insuranceForm.setResponsiveSteps(
            new FormLayout.ResponsiveStep("0", 1),
            new FormLayout.ResponsiveStep("650px", 2)
        );

        Button submitButton = new Button("Zarejestruj pacjenta", VaadinIcon.CHECK.create(), event -> registerPatient());
        submitButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button clearButton = new Button("Wyczyść", VaadinIcon.ERASER.create(), event -> resetForm());
        clearButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Button patientsListButton = new Button(
            "Przejdź do listy pacjentów",
            VaadinIcon.USERS.create(),
            event -> getUI().ifPresent(ui -> ui.navigate("patients"))
        );
        patientsListButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        HorizontalLayout actions = new HorizontalLayout(submitButton, clearButton, patientsListButton);
        actions.getStyle().set("margin-top", "1rem");

        Div formSection = createSection(
            "Dane pacjenta",
            personalForm,
            addressForm,
            insuranceForm,
            actions
        );

        page.add(header, formSection);
        add(page);
    }

    private void updateInsuranceFieldsVisibility() {
        boolean isPrivate = INSURANCE_PRIVATE.equals(insuranceTypeField.getValue());
        publicInsuranceNumberField.setVisible(!isPrivate);
        publicInsuranceValidUntilField.setVisible(!isPrivate);
        privateDiscountRateField.setVisible(isPrivate);
        employeeDiscountField.setVisible(isPrivate);
    }

    private void registerPatient() {
        if (loggedReceptionist == null) {
            showError("Brak aktywnej sesji pracownika recepcji.");
            return;
        }

        boolean isPrivate = INSURANCE_PRIVATE.equals(insuranceTypeField.getValue());
        RegisterPatientRequest request = new RegisterPatientRequest(
            nameField.getValue(),
            surnameField.getValue(),
            dateOfBirthField.getValue(),
            emailField.getValue(),
            phoneField.getValue(),
            cityField.getValue(),
            streetField.getValue(),
            buildingNumberField.getValue(),
            apartmentNumberField.getValue(),
            isPrivate,
            publicInsuranceNumberField.getValue(),
            publicInsuranceValidUntilField.getValue(),
            privateDiscountRateField.getValue(),
            Boolean.TRUE.equals(employeeDiscountField.getValue())
        );

        try {
            PatientRegistration registration = patientService.registerPatient(loggedReceptionist.getEntityId(), request);
            showSuccess(
                "Zarejestrowano pacjenta: "
                    + registration.getPatient().getName() + " " + registration.getPatient().getSurname() + "."
            );
            resetForm();
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException exception) {
            showError("Nie udało się zarejestrować pacjenta: " + exception.getMessage());
        }
    }

    private void resetForm() {
        nameField.clear();
        surnameField.clear();
        dateOfBirthField.clear();
        emailField.clear();
        phoneField.clear();
        cityField.clear();
        streetField.clear();
        buildingNumberField.clear();
        apartmentNumberField.clear();
        insuranceTypeField.setValue(INSURANCE_PUBLIC);
        publicInsuranceNumberField.clear();
        publicInsuranceValidUntilField.setValue(LocalDate.now().plusYears(1));
        privateDiscountRateField.setValue(BigDecimal.ZERO);
        employeeDiscountField.setValue(false);
        updateInsuranceFieldsVisibility();
    }
}
