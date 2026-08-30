package com.pustakaone.views.admin;

import com.pustakaone.dao.PengembalianDao;
import com.pustakaone.model.Peminjaman;
import com.pustakaone.views.*;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;

@Route(value = "admin/pengembalian", layout = MainLayout.class)
@PageTitle("Pengembalian - PustakaOne")
public class PengembalianView extends VerticalLayout {
    private final PengembalianDao dao;
    private final Grid<Peminjaman> grid = new Grid<>(Peminjaman.class, false);
    private final HorizontalLayout gridHeader = ViewUtil.sectionHeader("Menunggu Konfirmasi", 0);

    public PengembalianView(PengembalianDao dao) {
        addClassName("page-view");
        this.dao = dao;
        add(ViewUtil.title("Pengembalian"));

        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.addColumn(Peminjaman::getNamaSiswa).setHeader("Siswa");
        grid.addColumn(Peminjaman::getJudulBuku).setHeader("Buku");
        grid.addColumn(Peminjaman::getJatuhTempo).setHeader("Jatuh Tempo");
        grid.addColumn(Peminjaman::getDenda).setHeader("Denda");
        grid.addComponentColumn(p -> {
            Button terima = new Button("Terima", e -> acc(p));
            terima.addClassName("btn-primary-soft");
            Button tolak = new Button("Tolak", e -> tolak(p));
            tolak.addClassName("admin-danger-btn");
            HorizontalLayout actions = new HorizontalLayout(terima, tolak);
            actions.addClassName("admin-actions");
            return actions;
        }).setHeader("Aksi");
        add(gridHeader, grid);
        refresh();
    }

    private void acc(Peminjaman p) {
        try {
            dao.accKembalikan(p.getIdPeminjaman());
            refresh();
            ViewUtil.ok("Pengembalian diterima.");
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
        }
    }

    private void tolak(Peminjaman p) {
        try {
            dao.tolakKembalikan(p.getIdPeminjaman());
            refresh();
            ViewUtil.ok("Pengembalian ditolak.");
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
        }
    }

    private void refresh() {
        var items = dao.findMenungguKonfirmasi();
        grid.setItems(items);
        ViewUtil.updateSectionCount(gridHeader, items.size());
    }
}
