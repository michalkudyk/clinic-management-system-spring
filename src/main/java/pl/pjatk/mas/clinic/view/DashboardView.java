package pl.pjatk.mas.clinic.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;
import pl.pjatk.mas.clinic.model.Staff;
import pl.pjatk.mas.clinic.service.DemoAuthService;

import static pl.pjatk.mas.clinic.view.ViewSupport.LOGGED_ROLE_SESSION_ATTRIBUTE;
import static pl.pjatk.mas.clinic.view.ViewSupport.LOGGED_STAFF_SESSION_ATTRIBUTE;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedRole;
import static pl.pjatk.mas.clinic.view.ViewSupport.getLoggedStaff;

@Route("dashboard")
public class DashboardView extends VerticalLayout implements BeforeEnterObserver {

    private final DemoAuthService demoAuthService;

    public DashboardView(DemoAuthService demoAuthService) {
        this.demoAuthService = demoAuthService;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (getLoggedStaff().isEmpty() || getLoggedRole().isEmpty()) {
            event.forwardTo(HomeView.class);
            return;
        }

        buildContent();
    }

    private void buildContent() {
        removeAll();
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setPadding(false);
        setSpacing(false);
        getStyle()
            .set("min-height", "100vh")
            .set("background", "#f8fafc");

        Staff staff = getLoggedStaff().orElseThrow();
        String role = getLoggedRole().orElseThrow();

        VerticalLayout page = new VerticalLayout();
        page.setWidthFull();
        page.setMaxWidth("980px");
        page.setPadding(true);
        page.setSpacing(true);

        H1 title = new H1("Panel pracownika recepcji");
        if (!DemoAuthService.ROLE_RECEPTIONIST.equals(role)) {
            title.setText("Panel pracownika");
        }
        title.getStyle().set("margin", "0");

        Paragraph loggedInfo = new Paragraph(
            "Zalogowano: " + staff.getName() + " " + staff.getSurname()
                + " | Rola: " + demoAuthService.getRoleLabel(role)
        );
        loggedInfo.getStyle()
            .set("margin", "0")
            .set("color", "#475569");

        Button logoutButton = new Button("Wyloguj", VaadinIcon.SIGN_OUT.create(), event -> logout());
        logoutButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        HorizontalLayout header = new HorizontalLayout(new VerticalLayout(title, loggedInfo), logoutButton);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.START);
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        ((VerticalLayout) header.getComponentAt(0)).setPadding(false);
        ((VerticalLayout) header.getComponentAt(0)).setSpacing(false);

        page.add(header, createRolePanel(role));
        add(page);
    }

    private Div createRolePanel(String role) {
        Div panel = new Div();
        panel.getStyle()
            .set("background", "#ffffff")
            .set("border", "1px solid #e2e8f0")
            .set("border-radius", "8px")
            .set("box-shadow", "0 1px 2px rgba(15, 23, 42, 0.06)")
            .set("padding", "1.5rem")
            .set("width", "100%");

        if (DemoAuthService.ROLE_RECEPTIONIST.equals(role)) {
            H2 sectionTitle = new H2("Dostępne akcje");
            sectionTitle.getStyle().set("margin-top", "0");

            Div actionGrid = new Div();
            actionGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(220px, 1fr))")
                .set("gap", "1rem");

            actionGrid.add(
                createActionCard(
                    "Stwórz wizytę",
                    "Utwórz nowy termin dla pacjenta i wybranego lekarza.",
                    VaadinIcon.CALENDAR,
                    "appointments",
                    true
                ),
                createActionCard(
                    "Przeglądaj wizyty",
                    "Wyświetl zapisane wizyty w systemie.",
                    VaadinIcon.LIST,
                    "appointments/list",
                    true
                ),
                createActionCard(
                    "Zarejestruj pacjenta",
                    "Utwórz kartotekę nowego pacjenta i przypisz rodzaj ubezpieczenia.",
                    VaadinIcon.USER_CARD,
                    "patients/register",
                    true
                ),
                createActionCard(
                    "Anuluj wizytę",
                    "Anuluj zaplanowaną wizytę z poziomu listy wizyt.",
                    VaadinIcon.CLOSE_CIRCLE,
                    "appointments/list",
                    true
                ),
                createActionCard(
                    "Przeglądaj listę pacjentów",
                    "Wyświetl pacjentów, ich ubezpieczenie, status rejestracji i liczbę wizyt.",
                    VaadinIcon.USERS,
                    "patients",
                    true
                )
            );

            panel.add(sectionTitle, actionGrid);
            return panel;
        }

        Paragraph message = new Paragraph(
            DemoAuthService.ROLE_DOCTOR.equals(role)
                ? "Panel lekarza nie jest częścią wybranego przypadku użycia."
                : "Panel kierownika nie jest częścią wybranego przypadku użycia."
        );
        message.getStyle().set("margin", "0");
        panel.add(message);
        return panel;
    }

    private Div createActionCard(String title, String description, VaadinIcon icon, String route, boolean active) {
        Button actionButton = new Button(title, icon.create());
        actionButton.setWidthFull();
        if (active) {
            actionButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            actionButton.addClickListener(event -> getUI().ifPresent(ui -> ui.navigate(route)));
        } else {
            actionButton.setEnabled(false);
        }

        Paragraph descriptionText = new Paragraph(description);
        descriptionText.getStyle()
            .set("margin", "0")
            .set("color", "#64748b")
            .set("font-size", "0.9rem")
            .set("line-height", "1.35");

        Div card = new Div();
        card.getStyle()
            .set("border", "1px solid #e2e8f0")
            .set("border-radius", "8px")
            .set("padding", "1rem")
            .set("background", active ? "#ffffff" : "#f8fafc")
            .set("display", "flex")
            .set("flex-direction", "column")
            .set("gap", "0.75rem")
            .set("min-height", "155px")
            .set("justify-content", "space-between");

        if (!active) {
            Span badge = new Span("W przygotowaniu");
            badge.getStyle()
                .set("align-self", "flex-start")
                .set("border-radius", "999px")
                .set("background", "#e2e8f0")
                .set("color", "#475569")
                .set("font-size", "0.8rem")
                .set("font-weight", "600")
                .set("padding", "0.2rem 0.55rem");
            card.add(actionButton, descriptionText, badge);
            return card;
        }

        card.add(actionButton, descriptionText);
        return card;
    }

    private void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(LOGGED_STAFF_SESSION_ATTRIBUTE, null);
        session.setAttribute(LOGGED_ROLE_SESSION_ATTRIBUTE, null);
        getUI().ifPresent(ui -> ui.navigate(""));
    }

}
