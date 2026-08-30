package com.pustakaone.views;

import com.pustakaone.security.SessionService;
import com.pustakaone.service.AuthService;
import com.pustakaone.views.admin.AdminDashboardView;
import com.pustakaone.views.admin.BukuView;
import com.pustakaone.views.admin.KategoriView;
import com.pustakaone.views.admin.UserView;
import com.pustakaone.views.admin.EbookView;
import com.pustakaone.views.admin.PeminjamanView;
import com.pustakaone.views.admin.PengembalianView;
import com.pustakaone.views.admin.PembayaranView;
import com.pustakaone.views.admin.LaporanView;
import com.pustakaone.views.login.LoginView;
import com.pustakaone.views.siswa.SiswaDashboardView;
import com.pustakaone.views.siswa.CariBukuView;
import com.pustakaone.views.siswa.WishlistView;
import com.pustakaone.views.siswa.RiwayatView;
import com.pustakaone.views.siswa.EbookSiswaView;
import com.pustakaone.views.siswa.NotifikasiView;
import com.pustakaone.views.siswa.ProfilView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.router.HighlightConditions;
import com.vaadin.flow.router.RouterLink;

public class MainLayout extends AppLayout {
    public MainLayout(SessionService session, AuthService auth) {
        // Ganti /assets/img/logo.png dengan file logo kamu sendiri (taruh di
        // src/main/resources/META-INF/resources/assets/img/logo.png) untuk mengganti logo ini.
        com.vaadin.flow.component.html.Image logoImg = new com.vaadin.flow.component.html.Image("/assets/img/logo.png", "PustakaOne");
        Div mark = new Div(logoImg);
        mark.addClassName("app-logo-mark");
        H1 logo = new H1("PustakaOne");
        logo.getStyle().set("font-size", "1.15rem").set("margin", "0 0 0 4px");
        HorizontalLayout logoBox = new HorizontalLayout(mark, logo);
        logoBox.addClassName("app-logo-box");
        logoBox.setAlignItems(FlexComponent.Alignment.CENTER);
        logoBox.setSpacing(false);

        String namaUser = session.getUser() == null ? "" : session.getUser().getNamaLengkap();
        Span initials = new Span(inisial(namaUser));
        initials.addClassName("app-avatar");
        Span user = new Span(namaUser);
        user.addClassName("app-user");
        HorizontalLayout userBox = new HorizontalLayout(initials, user);
        userBox.addClassName("app-user-box");
        userBox.setAlignItems(FlexComponent.Alignment.CENTER);

        Button logout = new Button(new Icon(VaadinIcon.SIGN_OUT), e -> {
            auth.logout();
            getUI().ifPresent(ui -> ui.navigate(LoginView.class));
        });
        logout.getElement().setAttribute("title", "Keluar");
        logout.addClassName("app-logout");

        HorizontalLayout header = new HorizontalLayout(new DrawerToggle(), logoBox, userBox, logout);
        header.addClassName("app-header");
        header.setWidthFull();
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(logoBox);
        addToNavbar(header);

        VerticalLayout nav = new VerticalLayout();
        nav.addClassName("app-nav");
        nav.setPadding(false);
        nav.setSpacing(false);
        if (session.isAdmin()) {
            nav.add(link("Dashboard", VaadinIcon.DASHBOARD, AdminDashboardView.class),
                    link("Buku", VaadinIcon.BOOK, BukuView.class),
                    link("Kategori", VaadinIcon.TAGS, KategoriView.class),
                    link("Pengguna", VaadinIcon.USERS, UserView.class),
                    link("E-Book", VaadinIcon.TABLET, EbookView.class),
                    link("Peminjaman", VaadinIcon.EXCHANGE, PeminjamanView.class),
                    link("Pengembalian", VaadinIcon.ROTATE_LEFT, PengembalianView.class),
                    link("Pembayaran", VaadinIcon.CREDIT_CARD, PembayaranView.class),
                    link("Laporan", VaadinIcon.CHART, LaporanView.class));
        } else if (session.isSiswa()) {
            nav.add(link("Dashboard", VaadinIcon.HOME, SiswaDashboardView.class),
                    link("Cari Buku", VaadinIcon.SEARCH, CariBukuView.class),
                    link("Wishlist", VaadinIcon.HEART, WishlistView.class),
                    link("Peminjaman Saya", VaadinIcon.CLOCK, RiwayatView.class),
                    link("E-Book", VaadinIcon.TABLET, EbookSiswaView.class),
                    link("Notifikasi", VaadinIcon.BELL, NotifikasiView.class),
                    link("Profil", VaadinIcon.USER, ProfilView.class));
        }
        addToDrawer(nav);
    }

    private String inisial(String nama) {
        if (nama == null || nama.isBlank()) return "?";
        String[] parts = nama.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1 ? parts[1].substring(0, 1) : "";
        return (first + second).toUpperCase();
    }

    private RouterLink link(String text, VaadinIcon icon, Class<? extends Component> target) {
        RouterLink routerLink = new RouterLink(text, target);
        // Gunakan exact-location highlight agar route induk seperti /siswa
        // tidak ikut aktif saat berada di /siswa/cari-buku.
        routerLink.setHighlightCondition(HighlightConditions.sameLocation());
        routerLink.removeAll();
        routerLink.add(new Icon(icon), new Span(text));
        routerLink.addClassName("app-nav-link");
        return routerLink;
    }
}
