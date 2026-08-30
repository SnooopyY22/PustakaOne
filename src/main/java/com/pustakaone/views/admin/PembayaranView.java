package com.pustakaone.views.admin;

import com.pustakaone.dao.PembayaranDao;
import com.pustakaone.model.Pembayaran;
import com.pustakaone.security.SessionService;
import com.pustakaone.util.FileUploadUtil;
import com.pustakaone.views.*;
import com.vaadin.flow.component.Unit;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.*;

import java.util.List;
import java.util.Locale;

@Route(value = "admin/pembayaran", layout = MainLayout.class)
@PageTitle("Verifikasi Pembayaran - PustakaOne")
public class PembayaranView extends VerticalLayout {

    private static final String SUBFOLDER_BUKTI = "bukti-bayar";

    private final PembayaranDao dao;
    private final SessionService session;
    private final FileUploadUtil fileUploadUtil;

    private final Grid<Pembayaran> grid = new Grid<>(Pembayaran.class, false);
    private final HorizontalLayout gridHeader = ViewUtil.sectionHeader("Menunggu Verifikasi", 0);
    private final VerticalLayout empty = ViewUtil.emptyState("Tidak ada pembayaran yang cocok dengan pencarian.");

    private final TextField cari = new TextField();
    private final Select<String> filterStatus = new Select<>();

    /** Data mentah sesuai filter status yang dipilih (belum difilter kata kunci pencarian). */
    private List<Pembayaran> sumberData;

    public PembayaranView(PembayaranDao dao, SessionService session, FileUploadUtil fileUploadUtil) {
        addClassName("page-view");
        this.dao = dao;
        this.session = session;
        this.fileUploadUtil = fileUploadUtil;
        add(ViewUtil.title("Verifikasi Pembayaran"));

        // --- Baris pencarian & filter status ---
        cari.setPlaceholder("Cari nama siswa atau judul e-book...");
        cari.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        cari.setValueChangeMode(ValueChangeMode.LAZY);
        cari.setClearButtonVisible(true);
        cari.setWidth("320px");
        cari.addValueChangeListener(e -> applyFilter());

        filterStatus.setLabel(null);
        filterStatus.setItems("Menunggu Verifikasi", "Semua Riwayat", "Berhasil", "Gagal");
        filterStatus.setValue("Menunggu Verifikasi");
        filterStatus.addValueChangeListener(e -> {
            gridHeader.getChildren()
                    .filter(c -> c instanceof com.vaadin.flow.component.html.H3)
                    .map(c -> (com.vaadin.flow.component.html.H3) c)
                    .findFirst()
                    .ifPresent(h -> h.setText(filterStatus.getValue()));
            refresh();
        });

        HorizontalLayout toolbar = new HorizontalLayout(cari, filterStatus);
        toolbar.setAlignItems(FlexComponent.Alignment.CENTER);
        toolbar.addClassName("admin-toolbar");

        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.addColumn(Pembayaran::getNamaSiswa).setHeader("Siswa");
        grid.addColumn(Pembayaran::getJudulEbook).setHeader("E-Book");
        grid.addColumn(p -> "Rp " + String.format(Locale.forLanguageTag("id-ID"), "%,.0f", p.getJumlah())).setHeader("Jumlah");
        grid.addColumn(Pembayaran::getMetodePembayaran).setHeader("Metode");
        grid.addColumn(Pembayaran::getStatus).setHeader("Status");
        grid.addComponentColumn(p -> {
            Button lihatBukti = new Button("Lihat Bukti", new Icon(VaadinIcon.PICTURE), e -> lihatBukti(p));
            lihatBukti.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            return lihatBukti;
        }).setHeader("Bukti Transfer");
        grid.addComponentColumn(p -> {
            HorizontalLayout actions = new HorizontalLayout();
            actions.addClassName("admin-actions");
            if ("Pending".equals(p.getStatus())) {
                Button setuju = new Button("Setujui", e -> approve(p));
                setuju.addClassName("btn-primary-soft");
                Button tolak = new Button("Tolak", e -> reject(p));
                tolak.addClassName("admin-danger-btn");
                actions.add(setuju, tolak);
            } else {
                actions.add(new Paragraph("-"));
            }
            return actions;
        }).setHeader("Aksi");

        add(gridHeader, toolbar, grid, empty);
        refresh();
    }

    /** Buka dialog berisi foto bukti transfer yang diupload siswa. */
    private void lihatBukti(Pembayaran p) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Bukti Transfer - " + p.getNamaSiswa());
        dialog.setWidth("480px");

        String url = fileUploadUtil.urlPublik(p.getBuktiPembayaran(), SUBFOLDER_BUKTI);
        VerticalLayout content = new VerticalLayout();
        content.setPadding(false);
        content.setAlignItems(FlexComponent.Alignment.CENTER);

        if (url != null) {
            Image img = new Image(url, "Bukti transfer " + p.getNamaSiswa());
            img.setWidth(100, Unit.PERCENTAGE);
            img.getStyle().set("border-radius", "8px").set("max-height", "70vh").set("object-fit", "contain");
            content.add(img);
        } else {
            content.add(new Paragraph("Bukti transfer tidak ditemukan atau belum diupload."));
        }
        content.add(new Paragraph("E-Book: " + p.getJudulEbook() + " | Rp "
                + String.format(Locale.forLanguageTag("id-ID"), "%,.0f", p.getJumlah())));

        Button tutup = new Button("Tutup", e -> dialog.close());
        dialog.add(content);
        dialog.getFooter().add(tutup);
        dialog.open();
    }

    private void approve(Pembayaran p) {
        try {
            dao.approve(p.getIdPembayaran(), session.getUser().getIdUser());
            refresh();
            ViewUtil.ok("Pembayaran disetujui.");
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
            refresh();
        }
    }

    private void reject(Pembayaran p) {
        try {
            dao.reject(p.getIdPembayaran(), session.getUser().getIdUser());
            refresh();
            ViewUtil.ok("Pembayaran ditolak.");
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
            refresh();
        }
    }

    /** Ambil ulang data dari DB sesuai filter status yang aktif, lalu terapkan pencarian. */
    private void refresh() {
        String status = filterStatus.getValue();
        if ("Menunggu Verifikasi".equals(status)) {
            sumberData = dao.findPending();
        } else if ("Semua Riwayat".equals(status)) {
            sumberData = dao.findAll();
        } else {
            sumberData = dao.findAll().stream()
                    .filter(p -> status.equals(p.getStatus()))
                    .toList();
        }
        applyFilter();
    }

    /** Saring data yang sudah dimuat berdasarkan kata kunci pencarian nama siswa / judul e-book. */
    private void applyFilter() {
        if (sumberData == null) return;
        String keyword = cari.getValue() == null ? "" : cari.getValue().trim().toLowerCase(Locale.ROOT);
        List<Pembayaran> hasil = keyword.isEmpty()
                ? sumberData
                : sumberData.stream()
                    .filter(p -> (p.getNamaSiswa() != null && p.getNamaSiswa().toLowerCase(Locale.ROOT).contains(keyword))
                            || (p.getJudulEbook() != null && p.getJudulEbook().toLowerCase(Locale.ROOT).contains(keyword)))
                    .toList();

        grid.setItems(hasil);
        ViewUtil.updateSectionCount(gridHeader, hasil.size());
        grid.setVisible(!hasil.isEmpty());
        empty.setVisible(hasil.isEmpty());
    }
}
