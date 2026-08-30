package com.pustakaone.views.siswa;

import com.pustakaone.dao.*;
import com.pustakaone.model.Ebook;
import com.pustakaone.security.SessionService;
import com.pustakaone.util.FileUploadUtil;
import com.pustakaone.views.MainLayout;
import com.pustakaone.views.ViewUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

@Route(value = "siswa/ebook", layout = MainLayout.class)
@PageTitle("E-Book - PustakaOne")
public class EbookSiswaView extends VerticalLayout {

    private static final String SUBFOLDER = "ebook-cover";
    private static final NumberFormat RUPIAH = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));

    private final EbookDao dao;
    private final SessionService s;
    private final AksesEbookDao access;
    private final FileUploadUtil fileUploadUtil;
    private final Div grid = ViewUtil.bookGrid();
    private final HorizontalLayout sectionHeaderRow;

    public EbookSiswaView(EbookDao dao, SessionService s, AksesEbookDao access, FileUploadUtil fileUploadUtil) {
        addClassName("page-view");
        this.dao = dao;
        this.s = s;
        this.access = access;
        this.fileUploadUtil = fileUploadUtil;

        add(ViewUtil.title("E-Book"));
        add(new Paragraph("Koleksi e-book yang bisa langsung kamu baca setelah pembayaran diverifikasi."));

        sectionHeaderRow = ViewUtil.sectionHeader("Semua E-Book", 0);
        add(sectionHeaderRow, grid);

        refresh();
    }

    private void refresh() {
        List<Ebook> items = dao.findAllAktif();
        grid.removeAll();
        if (items.isEmpty()) {
            grid.add(ViewUtil.emptyState("Belum ada e-book yang tersedia saat ini."));
        } else {
            for (Ebook e : items) grid.add(card(e));
        }
        ViewUtil.updateSectionCount(sectionHeaderRow, items.size());
    }

    private Div card(Ebook e) {
        Div card = new Div();
        card.addClassName("book-card");

        String coverUrl = fileUploadUtil.urlPublik(e.getCover(), SUBFOLDER);
        Div coverWrap = (Div) ViewUtil.coverImage(coverUrl, e.getJudul());
        boolean own = access.hasAccess(s.getUser().getIdUser(), e.getIdEbook());
        Span priceBadge = ViewUtil.badge(own ? "Dimiliki" : RUPIAH.format(e.getHarga()), "badge-price");
        coverWrap.add(priceBadge);
        card.add(coverWrap);

        Div info = new Div();
        info.addClassName("book-info");
        Span kategoriLabel = new Span("E-BOOK");
        kategoriLabel.addClassName("book-kategori");
        Div judul = new Div();
        judul.addClassName("book-title");
        judul.setText(e.getJudul());
        Paragraph penulis = new Paragraph(e.getPenulis());
        penulis.addClassName("book-author");

        Button aksiBtn = new Button(own ? "Baca" : "Beli", x -> getUI().ifPresent(ui -> ui.navigate(EbookDetailView.class, e.getIdEbook())));
        aksiBtn.addClassName("btn-primary-soft");

        HorizontalLayout actions = new HorizontalLayout(aksiBtn);
        actions.addClassName("book-actions");

        info.add(kategoriLabel, judul, penulis, actions);
        card.add(info);
        return card;
    }
}
