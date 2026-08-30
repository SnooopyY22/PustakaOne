package com.pustakaone.views.admin;

import com.pustakaone.dao.KategoriDao;
import com.pustakaone.model.Kategori;
import com.pustakaone.views.*;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.*;

@Route(value = "admin/kategori", layout = MainLayout.class)
@PageTitle("Kategori - PustakaOne")
public class KategoriView extends VerticalLayout {
    private final KategoriDao dao;
    private final Grid<Kategori> grid = new Grid<>(Kategori.class, false);
    private final HorizontalLayout gridHeader = ViewUtil.sectionHeader("Daftar Kategori", 0);
    private Kategori edit;
    private final TextField nama = new TextField("Nama Kategori");
    private final TextArea desk = new TextArea("Deskripsi");

    public KategoriView(KategoriDao dao) {
        addClassName("page-view");
        this.dao = dao;
        add(ViewUtil.title("Kategori"));

        Button save = new Button("Simpan", e -> save());
        save.addClassName("btn-primary-soft");
        Button cancel = new Button("Batal", e -> { edit = null; clear(); });
        cancel.addClassName("btn-ghost");

        HorizontalLayout row = new HorizontalLayout(nama, desk, save, cancel);
        row.addClassName("admin-panel-row");
        VerticalLayout panel = new VerticalLayout(row);
        panel.addClassName("admin-panel");
        add(panel);

        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.addColumn(Kategori::getIdKategori).setHeader("ID");
        grid.addColumn(Kategori::getNamaKategori).setHeader("Nama");
        grid.addColumn(Kategori::getDeskripsi).setHeader("Deskripsi");
        grid.addComponentColumn(k -> {
            Button e1 = new Button("Edit", e -> load(k));
            e1.addClassName("btn-ghost");
            Button h1 = new Button("Hapus", e -> delete(k));
            h1.addClassName("admin-danger-btn");
            HorizontalLayout actions = new HorizontalLayout(e1, h1);
            actions.addClassName("admin-actions");
            return actions;
        }).setHeader("Aksi");
        grid.setWidthFull();
        add(gridHeader, grid);
        refresh();
    }

    private void load(Kategori k) {
        edit = k;
        nama.setValue(k.getNamaKategori());
        desk.setValue(k.getDeskripsi() == null ? "" : k.getDeskripsi());
    }

    private void clear() {
        nama.clear();
        desk.clear();
    }

    private void save() {
        try {
            if (nama.isEmpty()) { ViewUtil.error("Nama kategori wajib diisi."); return; }
            Kategori k = edit == null ? new Kategori() : edit;
            k.setNamaKategori(nama.getValue().trim());
            k.setDeskripsi(desk.getValue());
            if (edit == null) dao.insert(k); else dao.update(k);
            ViewUtil.ok("Tersimpan.");
            edit = null;
            clear();
            refresh();
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
        }
    }

    private void delete(Kategori k) {
        new ConfirmDialog("Hapus kategori?", "Kategori akan dihapus.", "Hapus", e -> {
            try {
                dao.delete(k.getIdKategori());
                refresh();
                ViewUtil.ok("Dihapus.");
            } catch (Exception x) {
                ViewUtil.error("Kategori masih digunakan oleh buku.");
            }
        }, "Batal", e -> {}).open();
    }

    private void refresh() {
        var items = dao.findAll();
        grid.setItems(items);
        ViewUtil.updateSectionCount(gridHeader, items.size());
    }
}
