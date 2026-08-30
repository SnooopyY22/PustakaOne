package com.pustakaone.views.admin;

import com.pustakaone.dao.UserDao;
import com.pustakaone.model.User;
import com.pustakaone.util.PasswordUtil;
import com.pustakaone.views.*;
import com.vaadin.flow.component.button.*;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.*;

@Route(value = "admin/user", layout = MainLayout.class)
@PageTitle("Pengguna - PustakaOne")
public class UserView extends VerticalLayout {
    private final UserDao dao;
    private final Grid<User> grid = new Grid<>(User.class, false);
    private final HorizontalLayout gridHeader = ViewUtil.sectionHeader("Daftar Pengguna", 0);
    private User edit;
    private final Select<Integer> role = new Select<>();
    private final TextField nisn = new TextField("NISN"), nama = new TextField("Nama Lengkap"),
            username = new TextField("Username"), kelas = new TextField("Kelas"),
            jurusan = new TextField("Jurusan"), hp = new TextField("No HP"), email = new TextField("Email");
    private final PasswordField password = new PasswordField("Password");

    public UserView(UserDao dao) {
        addClassName("page-view");
        this.dao = dao;
        add(ViewUtil.title("Pengguna"));

        role.setLabel("Role");
        role.setItems(1, 2);
        role.setItemLabelGenerator(x -> x == 1 ? "Admin" : "Siswa");

        Button save = new Button("Simpan", e -> save());
        save.addClassName("btn-primary-soft");
        Button cancel = new Button("Batal", e -> { edit = null; clear(); });
        cancel.addClassName("btn-ghost");
        HorizontalLayout actions = new HorizontalLayout(save, cancel);
        actions.addClassName("admin-actions");

        HorizontalLayout row1 = new HorizontalLayout(role, nisn, nama, username);
        row1.addClassName("admin-panel-row");
        HorizontalLayout row2 = new HorizontalLayout(kelas, jurusan, hp, email, password, actions);
        row2.addClassName("admin-panel-row");

        VerticalLayout panel = new VerticalLayout(row1, row2);
        panel.addClassName("admin-panel");
        add(panel);

        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.addColumn(User::getIdUser).setHeader("ID");
        grid.addColumn(User::getNamaLengkap).setHeader("Nama");
        grid.addColumn(User::getUsername).setHeader("Username");
        grid.addColumn(User::getNamaRole).setHeader("Role");
        grid.addColumn(User::getNisn).setHeader("NISN");
        grid.addColumn(User::getEmail).setHeader("Email");
        grid.addComponentColumn(u -> {
            Button e1 = new Button("Edit", e -> load(u));
            e1.addClassName("btn-ghost");
            Button r1 = new Button("Reset Password", e -> reset(u));
            r1.addClassName("btn-ghost");
            Button d1 = new Button("Hapus", e -> del(u));
            d1.addClassName("admin-danger-btn");
            HorizontalLayout rowActions = new HorizontalLayout(e1, r1, d1);
            rowActions.addClassName("admin-actions");
            return rowActions;
        }).setHeader("Aksi");
        grid.setWidthFull();
        add(gridHeader, grid);
        refresh();
    }

    private void load(User u) {
        edit = u;
        role.setValue(u.getIdRole());
        nisn.setValue(nvl(u.getNisn()));
        nama.setValue(nvl(u.getNamaLengkap()));
        username.setValue(nvl(u.getUsername()));
        kelas.setValue(nvl(u.getKelas()));
        jurusan.setValue(nvl(u.getJurusan()));
        hp.setValue(nvl(u.getNoHp()));
        email.setValue(nvl(u.getEmail()));
        password.clear();
    }

    private void clear() {
        role.clear(); nisn.clear(); nama.clear(); username.clear();
        kelas.clear(); jurusan.clear(); hp.clear(); email.clear(); password.clear();
    }

    private String nvl(String s) { return s == null ? "" : s; }

    private void save() {
        try {
            if (role.getValue() == null || nama.isEmpty() || username.isEmpty()) {
                ViewUtil.error("Role, nama, dan username wajib diisi.");
                return;
            }
            User u = edit == null ? new User() : edit;
            u.setIdRole(role.getValue());
            u.setNisn(blank(nisn.getValue()));
            u.setNamaLengkap(nama.getValue().trim());
            u.setUsername(username.getValue().trim());
            u.setKelas(blank(kelas.getValue()));
            u.setJurusan(blank(jurusan.getValue()));
            u.setNoHp(blank(hp.getValue()));
            u.setEmail(blank(email.getValue()));
            if (edit == null) {
                String plain = password.isEmpty() ? nvl(u.getNisn()) : password.getValue();
                if (plain.isBlank()) { ViewUtil.error("Password wajib diisi untuk admin."); return; }
                u.setPassword(PasswordUtil.hash(plain));
                u.setWajibGantiPassword(u.getIdRole() == 2);
                dao.insert(u);
            } else {
                dao.update(u);
            }
            ViewUtil.ok("Tersimpan.");
            edit = null;
            clear();
            refresh();
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
        }
    }

    private String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private void reset(User u) {
        try {
            String base = u.getNisn() == null ? "password" : u.getNisn();
            dao.resetPasswordKeNisn(u.getIdUser(), PasswordUtil.hash(base));
            refresh();
            ViewUtil.ok("Password direset.");
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
        }
    }

    private void del(User u) {
        new ConfirmDialog("Hapus pengguna?", "Data pengguna akan dihapus.", "Hapus", e -> {
            try {
                dao.delete(u.getIdUser());
                refresh();
            } catch (Exception x) {
                ViewUtil.error("Pengguna masih memiliki data terkait.");
            }
        }, "Batal", e -> {}).open();
    }

    private void refresh() {
        var items = dao.findAll();
        grid.setItems(items);
        ViewUtil.updateSectionCount(gridHeader, items.size());
    }
}
