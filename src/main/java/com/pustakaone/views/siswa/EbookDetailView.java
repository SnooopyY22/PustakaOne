package com.pustakaone.views.siswa;

import com.pustakaone.dao.*;
import com.pustakaone.model.Ebook;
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
import com.vaadin.flow.router.*;

import java.text.NumberFormat;
import java.util.Locale;

@Route(value = "siswa/ebook-detail", layout = MainLayout.class)
@PageTitle("Detail E-Book - PustakaOne")
public class EbookDetailView extends VerticalLayout implements HasUrlParameter<Integer> {

    private static final String SUBFOLDER = "ebook-cover";
    private static final NumberFormat RUPIAH = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));

    private final EbookDao dao;
    private final AksesEbookDao access;
    private final SessionService s;
    private final FileUploadUtil fileUploadUtil;
    private Ebook ebook;

    public EbookDetailView(EbookDao dao, AksesEbookDao access, SessionService s, FileUploadUtil fileUploadUtil) {
        addClassName("page-view");
        this.dao = dao;
        this.access = access;
        this.s = s;
        this.fileUploadUtil = fileUploadUtil;
    }

    @Override
    public void setParameter(BeforeEvent e, @OptionalParameter Integer id) {
        removeAll();
        if (id == null) { add(new Paragraph("Ebook tidak ditemukan.")); return; }
        ebook = dao.findById(id);
        if (ebook == null) { add(new Paragraph("Ebook tidak ditemukan.")); return; }

        RouterLink back = new RouterLink("Kembali ke E-Book", EbookSiswaView.class);
        back.getElement().getStyle().set("font-size", "13px").set("color", "var(--p-primary)");

        Div coverBox = new Div();
        coverBox.addClassName("detail-cover");
        String coverUrl = fileUploadUtil.urlPublik(ebook.getCover(), SUBFOLDER);
        if (coverUrl != null) {
            coverBox.add(new Image(coverUrl, ebook.getJudul()));
        } else {
            Div fallback = new Div();
            fallback.addClassName("book-cover-fallback");
            fallback.setText(ebook.getJudul());
            coverBox.add(fallback);
        }

        VerticalLayout info = new VerticalLayout();
        info.addClassName("detail-info");
        info.setPadding(false);
        Span badge = new Span("E-BOOK");
        badge.addClassName("book-kategori");
        H2 judul = new H2(ebook.getJudul());
        Paragraph penulis = new Paragraph("oleh " + nullSafe(ebook.getPenulis()));
        penulis.getStyle().set("margin", "0").set("color", "var(--lumo-secondary-text-color)");
        Paragraph deskripsi = new Paragraph(ebook.getDeskripsi() == null ? "Tidak ada deskripsi." : ebook.getDeskripsi());
        Paragraph halaman = new Paragraph(ebook.getJumlahHalaman() == null ? "" : ebook.getJumlahHalaman() + " halaman");
        halaman.getStyle().set("margin", "0").set("color", "var(--lumo-secondary-text-color)").set("font-size", "13px");

        boolean own = access.hasAccess(s.getUser().getIdUser(), id);
        Span harga = new Span(own ? "Sudah dimiliki" : RUPIAH.format(ebook.getHarga()));
        harga.addClassName("detail-price");

        Button aksi = own
                ? new Button("Baca E-Book", new Icon(VaadinIcon.BOOK), x -> getUI().ifPresent(ui -> ui.navigate(BacaEbookView.class, id)))
                : new Button("Bayar Sekarang", new Icon(VaadinIcon.CREDIT_CARD), x -> getUI().ifPresent(ui -> ui.navigate(BayarView.class, id)));
        aksi.addClassName("btn-primary-soft");
        aksi.getStyle().set("min-width", "200px").set("min-height", "42px");

        info.add(badge, judul, penulis, halaman, deskripsi, harga, aksi);

        HorizontalLayout hero = new HorizontalLayout(coverBox, info);
        hero.addClassName("detail-hero");

        add(back, hero);
    }

    private String nullSafe(String s) { return s == null ? "-" : s; }
}
