package com.pustakaone.views.admin;

import com.pustakaone.dao.BukuDao;
import com.pustakaone.dao.LaporanDao;
import com.pustakaone.model.Buku;
import com.pustakaone.security.SessionService;
import com.pustakaone.views.MainLayout;
import com.pustakaone.views.ViewUtil;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.Map;

@Route(value = "admin", layout = MainLayout.class)
@PageTitle("Dashboard Admin - PustakaOne")
public class AdminDashboardView extends VerticalLayout {

    public AdminDashboardView(BukuDao bukuDao, LaporanDao laporanDao, SessionService session) {
        addClassName("page-view");

        String nama = session.getUser() == null ? "Admin" : session.getUser().getNamaLengkap();

        try {
            Map<String, Object> stat = laporanDao.ambilStatistik();
            add(buildHero(nama, stat));

            HorizontalLayout header = ViewUtil.sectionHeader("Buku Terpopuler", 0);
            var top = bukuDao.findTopBorrowed(5);
            ViewUtil.updateSectionCount(header, top.size());
            add(header);

            if (top.isEmpty()) {
                add(ViewUtil.emptyState("Belum ada data peminjaman untuk ditampilkan."));
            } else {
                Grid<Buku> grid = new Grid<>(Buku.class, false);
                grid.addClassName("dashboard-grid");
                grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
                grid.addColumn(Buku::getJudul).setHeader("Judul").setAutoWidth(true);
                grid.addColumn(Buku::getPenulis).setHeader("Penulis").setAutoWidth(true);
                grid.addColumn(Buku::getJumlahPinjam).setHeader("Jumlah Pinjam").setAutoWidth(true);
                grid.setItems(top);
                grid.setAllRowsVisible(true);
                add(grid);
            }
        } catch (Exception e) {
            add(new Paragraph("Database belum dapat diakses: " + e.getMessage()));
        }
    }

    private VerticalLayout buildHero(String nama, Map<String, Object> stat) {
        VerticalLayout hero = new VerticalLayout();
        hero.addClassName("home-hero");
        hero.setPadding(false);
        hero.setSpacing(false);

        Paragraph eyebrow = new Paragraph("Panel Admin");
        eyebrow.addClassName("home-hero-eyebrow");
        H2 sapa = new H2("Halo, " + nama + " \uD83D\uDC4B");
        Paragraph sub = new Paragraph("Ringkasan kondisi perpustakaan hari ini -- koleksi, peminjaman, dan keterlambatan dalam satu pandangan.");

        HorizontalLayout stats = new HorizontalLayout(
                statPill("Total Buku", stat.get("totalBuku")),
                statPill("Kategori", stat.get("totalKategori")),
                statPill("Siswa", stat.get("totalSiswa")),
                statPill("Peminjaman Aktif", stat.get("totalPeminjamanAktif")),
                statPill("Terlambat", stat.get("totalTerlambat"))
        );
        stats.addClassName("stat-row");
        stats.getStyle().set("margin-top", "18px");

        hero.add(eyebrow, sapa, sub, stats);
        return hero;
    }

    private Div statPill(String label, Object value) {
        Div pill = new Div();
        pill.addClassName("stat-pill");
        Span labelSpan = new Span(label);
        Span valueSpan = new Span(String.valueOf(value));
        valueSpan.getElement().getStyle()
                .set("display", "block").set("font-size", "24px")
                .set("font-weight", "700").set("margin-top", "4px");
        pill.add(labelSpan, valueSpan);
        return pill;
    }
}
