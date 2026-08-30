package com.pustakaone.views.siswa;

import com.pustakaone.dao.*;
import com.pustakaone.model.*;
import com.pustakaone.security.SessionService;
import com.pustakaone.util.FileUploadUtil;
import com.pustakaone.views.MainLayout;
import com.pustakaone.views.ViewUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.*;

import java.util.List;

@Route(value = "siswa/cari-buku", layout = MainLayout.class)
@PageTitle("Cari Buku - PustakaOne")
public class CariBukuView extends VerticalLayout {

    private static final String SUBFOLDER = "cover";

    private final BukuDao buku;
    private final PeminjamanDao pinjam;
    private final WishlistDao wish;
    private final SessionService session;
    private final FileUploadUtil fileUploadUtil;
    private final TextField q = new TextField();
    private final ComboBox<Kategori> kategoriFilter = new ComboBox<>();
    private final Div grid = ViewUtil.bookGrid();
    private final HorizontalLayout sectionHeaderRow;

    public CariBukuView(BukuDao buku, KategoriDao kategori, PeminjamanDao pinjam, WishlistDao wish, SessionService session,
                         FileUploadUtil fileUploadUtil) {
        addClassName("page-view");
        this.buku = buku;
        this.pinjam = pinjam;
        this.wish = wish;
        this.session = session;
        this.fileUploadUtil = fileUploadUtil;

        add(ViewUtil.title("Cari Buku"));
        add(new Paragraph("Jelajahi seluruh koleksi buku fisik perpustakaan dan ajukan peminjaman langsung dari sini."));

        q.setPlaceholder("Cari judul atau nama penulis...");
        q.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        q.setClearButtonVisible(true);
        q.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.LAZY);
        q.addValueChangeListener(e -> refresh());

        kategoriFilter.setPlaceholder("Semua kategori");
        kategoriFilter.setItemLabelGenerator(Kategori::getNamaKategori);
        kategoriFilter.setItems(kategori.findAll());
        kategoriFilter.setClearButtonVisible(true);
        kategoriFilter.addValueChangeListener(e -> refresh());

        HorizontalLayout toolbar = new HorizontalLayout(q, kategoriFilter);
        toolbar.addClassName("catalog-toolbar");
        add(toolbar);

        sectionHeaderRow = ViewUtil.sectionHeader("Koleksi Buku", 0);
        add(sectionHeaderRow, grid);

        refresh();
    }

    private void refresh() {
        Integer idKategori = kategoriFilter.getValue() == null ? null : kategoriFilter.getValue().getIdKategori();
        List<Buku> hasil = buku.searchForSiswa(q.getValue(), idKategori);
        grid.removeAll();
        if (hasil.isEmpty()) {
            grid.add(ViewUtil.emptyState("Tidak ada buku yang cocok dengan pencarianmu. Coba kata kunci lain."));
        } else {
            for (Buku b : hasil) grid.add(card(b));
        }
        ViewUtil.updateSectionCount(sectionHeaderRow, hasil.size());
    }

    private Div card(Buku b) {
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

        Button pinjamBtn = new Button("Pinjam", e -> borrow(b));
        pinjamBtn.addClassName("btn-primary-soft");
        pinjamBtn.setEnabled(tersedia);
        Button wishBtn = new Button(new Icon(VaadinIcon.HEART_O), e -> {
            wish.tambah(session.getUser().getIdUser(), b.getIdBuku());
            ViewUtil.ok("Ditambahkan ke wishlist.");
        });
        wishBtn.addClassName("btn-ghost");
        wishBtn.getElement().setAttribute("title", "Tambah ke wishlist");

        HorizontalLayout actions = new HorizontalLayout(pinjamBtn, wishBtn);
        actions.addClassName("book-actions");

        info.add(kategoriLabel, judul, penulis, actions);
        card.add(info);
        return card;
    }

    private void borrow(Buku b) {
        try {
            if (b.getStokTersedia() <= 0) { ViewUtil.error("Stok habis."); return; }
            pinjam.ajukanPinjam(session.getUser().getIdUser(), b.getIdBuku());
            ViewUtil.ok("Pengajuan peminjaman dikirim.");
            refresh();
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
        }
    }
}
