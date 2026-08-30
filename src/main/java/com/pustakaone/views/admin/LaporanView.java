package com.pustakaone.views.admin;

import com.pustakaone.dao.LaporanDao;
import com.pustakaone.views.*;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;

import java.util.Map;

@Route(value = "admin/laporan", layout = MainLayout.class)
@PageTitle("Laporan - PustakaOne")
public class LaporanView extends VerticalLayout {

    public LaporanView(LaporanDao dao) {
        addClassName("page-view");
        add(ViewUtil.title("Laporan"));

        Map<String, Object> s = dao.ambilStatistik();
        HorizontalLayout stats = new HorizontalLayout(
                statPill("Total Buku", s.get("totalBuku")),
                statPill("Total Kategori", s.get("totalKategori")),
                statPill("Total Siswa", s.get("totalSiswa")),
                statPill("Peminjaman Aktif", s.get("totalPeminjamanAktif")),
                statPill("Terlambat", s.get("totalTerlambat")),
                statPill("Denda Terkumpul", s.get("totalDendaTerkumpul"))
        );
        stats.addClassName("stat-row");
        Div statsCard = new Div(stats);
        statsCard.addClassName("admin-panel");
        add(statsCard);

        HorizontalLayout header = ViewUtil.sectionHeader("Buku Paling Sering Dipinjam", 0);
        Grid<java.util.Map<String, Object>> g = new Grid<>();
        g.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        g.addColumn(x -> String.valueOf(x.get("judul"))).setHeader("Judul");
        g.addColumn(x -> String.valueOf(x.get("jumlahPinjam"))).setHeader("Jumlah Pinjam");
        var top = dao.topBukuDipinjam();
        g.setItems(top);
        ViewUtil.updateSectionCount(header, top.size());

        add(header, g);
    }

    private Div statPill(String label, Object value) {
        Div pill = new Div();
        pill.addClassName("stat-pill");
        pill.getStyle().set("background", "var(--p-primary-soft)").set("color", "var(--p-text)");
        Span labelSpan = new Span(label);
        labelSpan.getElement().getStyle().set("color", "var(--p-primary)");
        Span valueSpan = new Span(String.valueOf(value));
        valueSpan.getElement().getStyle()
                .set("display", "block").set("font-size", "22px")
                .set("font-weight", "700").set("margin-top", "4px").set("color", "var(--p-text)");
        pill.add(labelSpan, valueSpan);
        return pill;
    }
}
