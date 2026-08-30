package com.pustakaone.views.siswa;

import com.pustakaone.dao.BukuDao;
import com.pustakaone.dao.EbookDao;
import com.pustakaone.dao.PeminjamanDao;
import com.pustakaone.model.Buku;
import com.pustakaone.model.Peminjaman;
import com.pustakaone.security.SessionService;
import com.pustakaone.util.FileUploadUtil;
import com.pustakaone.views.MainLayout;
import com.pustakaone.views.ViewUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;
import java.util.stream.Collectors;

@Route(value = "siswa", layout = MainLayout.class)
@PageTitle("Dashboard Siswa - PustakaOne")
public class SiswaDashboardView extends VerticalLayout {

    private static final String SUBFOLDER = "cover";

    public SiswaDashboardView(SessionService s, BukuDao buku, PeminjamanDao pinjam, EbookDao ebook,
                               FileUploadUtil fileUploadUtil) {
        addClassName("page-view");

        String nama = s.getUser().getNamaLengkap();
        List<Peminjaman> riwayat = pinjam.findByUser(s.getUser().getIdUser());
        long sedangDipinjam = riwayat.stream().filter(p -> "Dipinjam".equalsIgnoreCase(p.getStatus())).count();
        List<Buku> koleksi = buku.searchForSiswa("", null);
        long totalEbook = ebook.findAllAktif().size();

        add(buildHero(nama, koleksi.size(), sedangDipinjam, totalEbook));

        Div grid = ViewUtil.bookGrid();
        List<Buku> featured = koleksi.stream().limit(10).collect(Collectors.toList());
        HorizontalLayout header = ViewUtil.sectionHeader("Koleksi Terbaru", featured.size());
        add(header, grid);

        if (featured.isEmpty()) {
            grid.add(ViewUtil.emptyState("Koleksi buku belum tersedia."));
        } else {
            for (Buku b : featured) grid.add(card(b, fileUploadUtil));
        }
    }

    private VerticalLayout buildHero(String nama, int totalBuku, long sedangDipinjam, long totalEbook) {
        VerticalLayout hero = new VerticalLayout();
        hero.addClassName("home-hero");
        hero.setPadding(false);
        hero.setSpacing(false);

        Paragraph eyebrow = new Paragraph("Selamat datang");
        eyebrow.addClassName("home-hero-eyebrow");
        H2 sapa = new H2("Halo, " + nama + " \uD83D\uDC4B");
        Paragraph sub = new Paragraph("Temukan buku baru, lanjutkan bacaan e-book, dan pantau semua peminjamanmu di satu tempat.");

        HorizontalLayout stats = new HorizontalLayout(
                statPill("Koleksi Buku", String.valueOf(totalBuku)),
                statPill("Sedang Dipinjam", String.valueOf(sedangDipinjam)),
                statPill("E-Book Tersedia", String.valueOf(totalEbook))
        );
        stats.addClassName("stat-row");
        stats.getStyle().set("margin-top", "18px");

        hero.add(eyebrow, sapa, sub, stats);
        return hero;
    }

    private Div statPill(String label, String value) {
        Div pill = new Div();
        pill.addClassName("stat-pill");
        Span labelSpan = new Span(label);
        Span valueSpan = new Span(value);
        valueSpan.getElement().getStyle()
                .set("display", "block").set("font-size", "24px")
                .set("font-weight", "700").set("margin-top", "4px");
        pill.add(labelSpan, valueSpan);
        return pill;
    }

    private Div card(Buku b, FileUploadUtil fileUploadUtil) {
        Div card = new Div();
        card.addClassName("book-card");

        String coverUrl = fileUploadUtil.urlPublik(b.getCover(), SUBFOLDER);
        Div coverWrap = (Div) ViewUtil.coverImage(coverUrl, b.getJudul());
        boolean tersedia = b.getStokTersedia() > 0;
        Span stokBadge = ViewUtil.badge(tersedia ? "Tersedia" : "Kosong", tersedia ? "badge-success" : "badge-danger");
        coverWrap.add(stokBadge);
        card.add(coverWrap);

        Div info = new Div();
        info.addClassName("book-info");
        Span kategoriLabel = new Span(b.getNamaKategori() == null ? "" : b.getNamaKategori());
        kategoriLabel.addClassName("book-kategori");
        Div judul = new Div();
        judul.addClassName("book-title");
        judul.setText(b.getJudul());
        Paragraph penulis = new Paragraph(b.getPenulis());
        penulis.addClassName("book-author");

        Button lihat = new Button("Lihat di Katalog", e -> getUI().ifPresent(ui -> ui.navigate(CariBukuView.class)));
        lihat.addClassName("btn-ghost");
        HorizontalLayout actions = new HorizontalLayout(lihat);
        actions.addClassName("book-actions");

        info.add(kategoriLabel, judul, penulis, actions);
        card.add(info);
        return card;
    }
}
