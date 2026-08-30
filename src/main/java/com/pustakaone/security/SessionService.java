package com.pustakaone.security;

import com.pustakaone.model.User;
import com.vaadin.flow.server.VaadinSession;
import org.springframework.stereotype.Component;

/**
 * Pengganti pola "session.setAttribute("user", ...)" di servlet lama.
 * Vaadin punya VaadinSession sendiri yang membungkus HttpSession -- di sinilah
 * kita simpan objek User yang sedang login, supaya semua View bisa baca lewat
 * satu tempat yang konsisten (mirip peran AuthFilter/RoleFilter dulu, tapi
 * dicek di level navigasi lewat AccessControl, lihat kelas itu).
 */
@Component
public class SessionService {

    private static final String ATTR_USER = "pustakaone.user";

    public void login(User user) {
        VaadinSession.getCurrent().setAttribute(ATTR_USER, user);
    }

    public void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(ATTR_USER, null);
            session.close();
        }
    }

    public User getUser() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return null;
        }
        return (User) session.getAttribute(ATTR_USER);
    }

    public boolean isLoggedIn() {
        return getUser() != null;
    }

    /** idRole: 1 = Admin, 2 = Siswa (sama seperti tabel role di versi asli). */
    public boolean isAdmin() {
        User u = getUser();
        return u != null && u.getIdRole() == 1;
    }

    public boolean isSiswa() {
        User u = getUser();
        return u != null && u.getIdRole() == 2;
    }
}
