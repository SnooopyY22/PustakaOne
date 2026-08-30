package com.pustakaone.views.login;

import com.pustakaone.model.User;
import com.pustakaone.service.AuthService;
import com.pustakaone.views.admin.AdminDashboardView;
import com.pustakaone.views.siswa.GantiPasswordWajibView;
import com.pustakaone.views.siswa.SiswaDashboardView;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.*;

import java.util.Optional;

@Route("login")
@RouteAlias("")
@PageTitle("Login - PustakaOne")
public class LoginView extends HorizontalLayout {

    // Beberapa cover koleksi yang sudah ada di project, dipakai sebagai kolase visual di halaman login.
    private static final String[] COVER_SAMPLES = {
            "0ab94c18-7499-4924-a274-0f0156bcf485.jpeg",
            "1504364f-bbb7-4cde-b2c1-b0d20b3aea54.jpeg",
            "203acbf5-ce98-4587-9510-89e7bdbdfc61.jpeg",
            "278f5aa9-4ef5-4dbf-96d5-1bdccde0e7a3.jpeg"
    };

    public LoginView(AuthService auth) {
        addClassName("login-page");
        setSizeFull();
        setSpacing(false);
        setPadding(false);

        add(buildVisualSide(), buildFormSide(auth));
    }

    private VerticalLayout buildVisualSide() {
        VerticalLayout visual = new VerticalLayout();
        visual.addClassName("login-visual");
        visual.setSizeFull();
        visual.setSpacing(false);
        visual.setPadding(false);

        Div mark = new Div(new Image("/assets/img/logo.png", "PustakaOne"));
        mark.addClassName("login-brand-mark");
        Span brandText = new Span("PustakaOne");
        HorizontalLayout brand = new HorizontalLayout(mark, brandText);
        brand.addClassName("login-brand");
        brand.setAlignItems(FlexComponent.Alignment.CENTER);

        H1 headline = new H1("Perpustakaan digital sekolahmu, dalam satu genggaman.");
        Paragraph sub = new Paragraph("Pinjam buku fisik, baca e-book, dan pantau riwayat peminjaman — semua dalam satu platform yang rapi dan mudah dipakai.");

        HorizontalLayout coverStrip = new HorizontalLayout();
        coverStrip.addClassName("login-cover-strip");
        double[] rotations = {-6, 3, -3, 6};
        for (int i = 0; i < COVER_SAMPLES.length; i++) {
            Image img = new Image("/assets/img/cover/" + COVER_SAMPLES[i], "Koleksi buku");
            img.getElement().getStyle().set("--r", rotations[i % rotations.length] + "deg");
            coverStrip.add(img);
        }

        visual.add(brand, headline, sub, coverStrip);
        return visual;
    }

    private VerticalLayout buildFormSide(AuthService auth) {
        VerticalLayout formSide = new VerticalLayout();
        formSide.addClassName("login-form-side");
        formSide.setSizeFull();
        formSide.setAlignItems(FlexComponent.Alignment.CENTER);
        formSide.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);

        TextField nisn = new TextField("NISN");
        nisn.addClassName("login-field");
        nisn.setPrefixComponent(new Icon(VaadinIcon.USER));
        PasswordField password = new PasswordField("Password");
        password.addClassName("login-field");
        password.setPrefixComponent(new Icon(VaadinIcon.LOCK));
        nisn.setRequired(true);
        password.setRequired(true);

        Button login = new Button("Masuk", e -> {
            Optional<User> result = auth.login(nisn.getValue(), password.getValue());
            if (result.isEmpty()) {
                Notification n = Notification.show("NISN atau password salah.");
                n.addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            User u = result.get();
            if (u.getIdRole() == 1) getUI().ifPresent(ui -> ui.navigate(AdminDashboardView.class));
            else if (u.isWajibGantiPassword()) getUI().ifPresent(ui -> ui.navigate(GantiPasswordWajibView.class));
            else getUI().ifPresent(ui -> ui.navigate(SiswaDashboardView.class));
        });
        login.addClassName("login-button");
        login.addClickShortcut(Key.ENTER);

        H2 title = new H2("Selamat datang kembali");
        title.addClassName("login-title");
        Paragraph subtitle = new Paragraph("Masuk untuk melanjutkan aktivitas membacamu.");
        subtitle.addClassName("login-subtitle");

        VerticalLayout card = new VerticalLayout(title, subtitle, nisn, password, login);
        card.addClassName("login-card");
        card.setWidth("min(420px, 92vw)");
        card.setPadding(true);
        card.setSpacing(true);

        formSide.add(card);
        return formSide;
    }
}