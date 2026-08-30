package com.pustakaone.security;

import com.pustakaone.views.login.LoginView;
import com.pustakaone.views.admin.AdminDashboardView;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

@Component
public class AccessControl implements VaadinServiceInitListener {
    private final SessionService sessionService;
    public AccessControl(SessionService sessionService) { this.sessionService = sessionService; }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(e -> {
            UI ui = e.getUI();
            ui.addBeforeEnterListener(this::beforeEnter);
        });
    }

    private void beforeEnter(BeforeEnterEvent event) {
        Class<?> target = event.getNavigationTarget();
        if (target == null || target.equals(LoginView.class)) return;
        if (!sessionService.isLoggedIn()) { event.rerouteTo(LoginView.class); return; }
        String name = target.getName();
        // BUGFIX: sebelumnya siswa/admin yang login tapi salah role di-reroute diam-diam
        // ke LoginView (membingungkan -- seolah belum login). AksesDitolakView sudah
        // dibuat khusus untuk menampilkan pesan 403 yang jelas lewat
        // rerouteToError(AksesDitolakException.class, ...), tapi AksesDitolakException
        // itu sendiri tidak pernah didefinisikan di sini sehingga project GAGAL DI-COMPILE
        // (AksesDitolakView.java butuh kelas ini). Ditambahkan sebagai inner class di bawah,
        // dan dipakai di sini supaya pesan 403 benar-benar muncul untuk role yang salah.
        if (name.contains(".views.admin.") && !sessionService.isAdmin()) {
            event.rerouteToError(AksesDitolakException.class, "Anda tidak punya akses ke halaman admin.");
            return;
        }
        if (name.contains(".views.siswa.") && !sessionService.isSiswa()) {
            event.rerouteToError(AksesDitolakException.class, "Anda tidak punya akses ke halaman siswa.");
        }
    }

    /** Dilempar (lewat rerouteToError) saat user login tapi role-nya tidak sesuai target halaman. */
    public static class AksesDitolakException extends RuntimeException {
    }
}
