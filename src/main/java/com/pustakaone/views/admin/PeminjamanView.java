package com.pustakaone.views.admin;

import com.pustakaone.dao.PeminjamanDao;
import com.pustakaone.model.Peminjaman;
import com.pustakaone.views.*;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.*;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Route(value = "admin/peminjaman", layout = MainLayout.class)
@PageTitle("Peminjaman - PustakaOne")
public class PeminjamanView extends VerticalLayout {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PeminjamanDao dao;
    private final Grid<Peminjaman> grid = new Grid<>(Peminjaman.class, false);
    private final HorizontalLayout gridHeader = ViewUtil.sectionHeader("Daftar Pengajuan", 0);
    private final VerticalLayout empty = ViewUtil.emptyState("Tidak ada peminjaman yang cocok dengan pencarian.");

    private final TextField cari = new TextField();
    private final Select<String> filterStatus = new Select<>();

    /** Data mentah sesuai filter status yang dipilih (belum difilter kata kunci pencarian). */
    private List<Peminjaman> sumberData;

    public PeminjamanView(PeminjamanDao dao) {
        addClassName("page-view");
        this.dao = dao;
        add(ViewUtil.title("Peminjaman"));

        // --- Baris pencarian nama siswa peminjam & filter status ---
        cari.setPlaceholder("Cari nama siswa peminjam atau judul buku...");
        cari.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        cari.setValueChangeMode(ValueChangeMode.LAZY);
        cari.setClearButtonVisible(true);
        cari.setWidth("320px");
        cari.addValueChangeListener(e -> applyFilter());

        filterStatus.setLabel(null);
        filterStatus.setItems("Pengajuan", "Semua Riwayat", "Dipinjam", "Terlambat", "Dikembalikan", "Ditolak");
        filterStatus.setValue("Pengajuan");
        filterStatus.addValueChangeListener(e -> {
            String label = "Semua Riwayat".equals(filterStatus.getValue())
                    ? "Semua Riwayat Peminjaman"
                    : "Daftar " + filterStatus.getValue();
            gridHeader.getChildren()
                    .filter(c -> c instanceof H3)
                    .map(c -> (H3) c)
                    .findFirst()
                    .ifPresent(h -> h.setText(label));
            refresh();
        });

        HorizontalLayout toolbar = new HorizontalLayout(cari, filterStatus);
        toolbar.setAlignItems(FlexComponent.Alignment.CENTER);
        toolbar.addClassName("admin-toolbar");

        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.addColumn(Peminjaman::getIdPeminjaman).setHeader("ID");
        grid.addColumn(Peminjaman::getNamaSiswa).setHeader("Siswa Peminjam");
        grid.addColumn(Peminjaman::getJudulBuku).setHeader("Buku yang Dipinjam");
        grid.addColumn(p -> p.getTanggalPinjam() == null ? "-" : p.getTanggalPinjam().format(FMT)).setHeader("Tanggal Pinjam");
        grid.addColumn(p -> p.getJatuhTempo() == null ? "-" : p.getJatuhTempo().format(FMT)).setHeader("Jatuh Tempo");
        grid.addColumn(Peminjaman::getStatus).setHeader("Status");
        grid.addComponentColumn(p -> {
            HorizontalLayout actions = new HorizontalLayout();
            actions.addClassName("admin-actions");
            if ("Pengajuan".equals(p.getStatus())) {
                Button setuju = new Button("Setujui", e -> acc(p));
                setuju.addClassName("btn-primary-soft");
                Button tolak = new Button("Tolak", e -> tolak(p));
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

    private void acc(Peminjaman p) {
        try {
            dao.accPinjam(p.getIdPeminjaman());
            refresh();
            ViewUtil.ok("Peminjaman disetujui.");
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
            refresh();
        }
    }

    private void tolak(Peminjaman p) {
        try {
            dao.tolakPinjam(p.getIdPeminjaman());
            refresh();
            ViewUtil.ok("Pengajuan ditolak.");
        } catch (Exception e) {
            ViewUtil.error(e.getMessage());
            refresh();
        }
    }

    /** Ambil ulang data dari DB sesuai filter status yang aktif, lalu terapkan pencarian. */
    private void refresh() {
        String status = filterStatus.getValue();
        if ("Pengajuan".equals(status)) {
            sumberData = dao.findPengajuanAdmin();
        } else if ("Semua Riwayat".equals(status)) {
            sumberData = dao.findAllAdmin();
        } else {
            sumberData = dao.findByStatus(status);
        }
        applyFilter();
    }

    /** Saring data yang sudah dimuat berdasarkan kata kunci pencarian nama siswa peminjam / judul buku. */
    private void applyFilter() {
        if (sumberData == null) return;
        String keyword = cari.getValue() == null ? "" : cari.getValue().trim().toLowerCase(Locale.ROOT);
        List<Peminjaman> hasil = keyword.isEmpty()
                ? sumberData
                : sumberData.stream()
                    .filter(p -> (p.getNamaSiswa() != null && p.getNamaSiswa().toLowerCase(Locale.ROOT).contains(keyword))
                            || (p.getJudulBuku() != null && p.getJudulBuku().toLowerCase(Locale.ROOT).contains(keyword)))
                    .toList();

        grid.setItems(hasil);
        ViewUtil.updateSectionCount(gridHeader, hasil.size());
        grid.setVisible(!hasil.isEmpty());
        empty.setVisible(hasil.isEmpty());
    }
}
