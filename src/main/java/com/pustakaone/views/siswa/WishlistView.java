package com.pustakaone.views.siswa;

import com.pustakaone.dao.*;
import com.pustakaone.model.Buku;
import com.pustakaone.security.SessionService;
import com.pustakaone.util.FileUploadUtil;
import com.pustakaone.views.MainLayout;
import com.pustakaone.views.ViewUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;

import java.util.List;

@Route(value = "siswa/wishlist", layout = MainLayout.class)
@PageTitle("Wishlist - PustakaOne")
public class WishlistView extends VerticalLayout {

    private static final String SUBFOLDER = "cover";

    private final WishlistDao dao;
    private final SessionService s;
    private final PeminjamanDao pinjam;
    private final FileUploadUtil fileUploadUtil;
    private final Div grid = ViewUtil.bookGrid();
    private final HorizontalLayout sectionHeaderRow;

    public WishlistView(WishlistDao dao, SessionService s, PeminjamanDao pinjam, FileUploadUtil fileUploadUtil) {
        addClassName("page-view");
        this.dao = dao;
        this.s = s;
        this.pinjam = pinjam;
        this.fileUploadUtil = fileUploadUtil;

        add(ViewUtil.title("Wishlist"));
        add(new Paragraph("Buku-buku yang kamu simpan untuk dipinjam nanti."));

        sectionHeaderRow = ViewUtil.sectionHeader("Buku Disimpan", 0);
        add(sectionHeaderRow, grid);

        refresh();
    }

    private void refresh() {
        List<Buku> items = dao.findByUser(s.getUser().getIdUser());
        grid.removeAll();
        if (items.isEmpty()) {
            grid.add(ViewUtil.emptyState("Wishlist kamu masih kosong. Tambahkan buku favorit dari halaman Cari Buku."));
        } else {
            for (Buku b : items) grid.add(card(b));
        }
        ViewUtil.updateSectionCount(sectionHeaderRow, items.size());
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
        Button hapusBtn = new Button(new Icon(VaadinIcon.TRASH), e -> {
            dao.hapus(s.getUser().getIdUser(), b.getIdBuku());
            refresh();
        });
        hapusBtn.addClassName("btn-ghost");
        hapusBtn.getElement().setAttribute("title", "Hapus dari wishlist");

        HorizontalLayout actions = new HorizontalLayout(pinjamBtn, hapusBtn);
        actions.addClassName("book-actions");

        info.add(kategoriLabel, judul, penulis, actions);
        card.add(info);
        return card;
    }

    private void borrow(Buku b) {
        try {
            pinjam.ajukanPinjam(s.getUser().getIdUser(), b.getIdBuku());
            ViewUtil.ok("Pengajuan dikirim.");
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
        }
    }
}
