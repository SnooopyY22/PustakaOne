package com.pustakaone.views.admin;

import com.pustakaone.dao.BukuDao;
import com.pustakaone.dao.KategoriDao;
import com.pustakaone.model.Buku;
import com.pustakaone.model.Kategori;
import com.pustakaone.security.AdminView;
import com.pustakaone.util.FileUploadUtil;
import com.pustakaone.views.MainLayout;
import com.pustakaone.views.ViewUtil;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.io.IOException;
import java.util.List;

/**
 * Pengganti BukuServlet ("/admin/buku") + buku.jsp.
 *   - Grid                 -> pengganti <table class="data-table"> daftar buku
 *   - FormLayout di atas   -> pengganti <form ... enctype="multipart/form-data">
 *   - Upload (MemoryBuffer)-> pengganti <input type="file" name="cover"> + request.getPart("cover")
 *   - Tombol Edit/Hapus per baris -> pengganti link action=edit / action=delete
 * Semua aturan bisnis (insert/update/delete, cover lama dihapus saat diganti,
 * FK constraint saat hapus) dipertahankan sama persis lewat BukuDao.
 */
@Route(value = "admin/buku", layout = MainLayout.class)
@PageTitle("Koleksi Buku - PustakaOne")
public class BukuView extends VerticalLayout implements AdminView, BeforeEnterObserver {

    private static final String SUBFOLDER = "cover";

    private final BukuDao bukuDao;
    private final KategoriDao kategoriDao;
    private final FileUploadUtil fileUploadUtil;

    private final Grid<Buku> grid = new Grid<>();

    // ---- Form state ----
    private final ComboBox<Kategori> fKategori = new ComboBox<>("Kategori");
    private final TextField fJudul = new TextField("Judul Buku");
    private final TextField fPenulis = new TextField("Penulis");
    private final TextField fPenerbit = new TextField("Penerbit");
    private final IntegerField fTahunTerbit = new IntegerField("Tahun Terbit");
    private final TextField fIsbn = new TextField("ISBN");
    private final TextField fRak = new TextField("Lokasi Rak");
    private final IntegerField fStokTotal = new IntegerField("Stok Total");
    private final Select<String> fKondisi = new Select<>();
    private final Image coverPreview = new Image();
    private final MemoryBuffer coverBuffer = new MemoryBuffer();
    private final Upload coverUpload = new Upload(coverBuffer);
    private final com.vaadin.flow.component.html.H3 formTitle = new com.vaadin.flow.component.html.H3("Tambah Buku Baru");
    private final com.vaadin.flow.component.button.Button btnSimpan = new com.vaadin.flow.component.button.Button("Tambah Buku");
    private final com.vaadin.flow.component.button.Button btnBatal = new com.vaadin.flow.component.button.Button("Batal");

    private Buku bukuEdit; // null = mode tambah baru
    private HorizontalLayout gridHeader;

    public BukuView(BukuDao bukuDao, KategoriDao kategoriDao, FileUploadUtil fileUploadUtil) {
        addClassName("page-view");
        this.bukuDao = bukuDao;
        this.kategoriDao = kategoriDao;
        this.fileUploadUtil = fileUploadUtil;

        setSizeFull();
        add(ViewUtil.title("Koleksi Buku"));
        add(new com.vaadin.flow.component.html.Paragraph("Kelola seluruh koleksi buku fisik di perpustakaan."));

        add(buildForm());
        add(buildGrid());

        refreshKategori();
        resetForm();
        refreshGrid();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        // Setara pengecekan "GET /admin/buku?action=edit&id=X" -> buka lewat query parameter juga didukung.
        event.getLocation().getQueryParameters().getSingleParameter("id").ifPresent(id -> {
            try {
                Buku b = bukuDao.findById(Integer.parseInt(id));
                if (b != null) {
                    isiFormUntukEdit(b);
                }
            } catch (NumberFormatException ignored) {
            }
        });
    }

    private VerticalLayout buildForm() {
        fKondisi.setLabel("Kondisi");
        fKondisi.setItems("Aktif", "Rusak", "Hilang");
        fKondisi.setValue("Aktif");

        fKategori.setItemLabelGenerator(Kategori::getNamaKategori);
        fJudul.setRequiredIndicatorVisible(true);
        fPenulis.setRequiredIndicatorVisible(true);
        fStokTotal.setMin(0);
        fStokTotal.setValue(1);
        fTahunTerbit.setMin(1900);
        fTahunTerbit.setMax(2100);

        coverPreview.setWidth("120px");
        coverPreview.setVisible(false);
        coverUpload.setAcceptedFileTypes("image/*");
        coverUpload.setMaxFiles(1);

        com.vaadin.flow.component.orderedlayout.FlexLayout row1 = new com.vaadin.flow.component.orderedlayout.FlexLayout(fKategori, fJudul);
        com.vaadin.flow.component.orderedlayout.FlexLayout row2 = new com.vaadin.flow.component.orderedlayout.FlexLayout(fPenulis, fPenerbit);
        com.vaadin.flow.component.orderedlayout.FlexLayout row3 = new com.vaadin.flow.component.orderedlayout.FlexLayout(fTahunTerbit, fIsbn);
        com.vaadin.flow.component.orderedlayout.FlexLayout row4 = new com.vaadin.flow.component.orderedlayout.FlexLayout(fRak, fStokTotal, fKondisi);
        for (com.vaadin.flow.component.orderedlayout.FlexLayout row : List.of(row1, row2, row3, row4)) {
            row.setWidthFull();
            row.getStyle().set("gap", "1rem");
            row.getChildren().forEach(c -> ((com.vaadin.flow.component.HasSize) c).setWidth("100%"));
        }

        btnSimpan.addClickListener(this::simpan);
        btnSimpan.addClassName("btn-primary-soft");
        btnBatal.addClickListener((ClickEvent<com.vaadin.flow.component.button.Button> e) -> resetForm());
        btnBatal.addClassName("btn-ghost");
        btnBatal.setVisible(false);

        HorizontalLayout actions = new HorizontalLayout(btnSimpan, btnBatal);
        actions.addClassName("admin-actions");

        VerticalLayout form = new VerticalLayout(formTitle, row1, row2, row3, row4,
                new Span("Cover Buku"), coverPreview, coverUpload, actions);
        form.addClassName("admin-panel");
        return form;
    }

    private VerticalLayout buildGrid() {
        grid.setSizeFull();
        grid.addThemeVariants(com.vaadin.flow.component.grid.GridVariant.LUMO_ROW_STRIPES,
                com.vaadin.flow.component.grid.GridVariant.LUMO_NO_BORDER);

        grid.addColumn(new ComponentRenderer<>(b -> {
            String url = b.getCover() != null ? fileUploadUtil.urlPublik(b.getCover(), SUBFOLDER) : null;
            if (url != null) {
                Image img = new Image(url, b.getJudul());
                img.addClassName("admin-cover-thumb");
                return img;
            }
            return new Span("No Cover");
        })).setHeader("Cover").setAutoWidth(true).setFlexGrow(0);

        grid.addColumn(Buku::getJudul).setHeader("Judul").setAutoWidth(true);
        grid.addColumn(Buku::getPenulis).setHeader("Penulis").setAutoWidth(true);
        grid.addColumn(Buku::getNamaKategori).setHeader("Kategori").setAutoWidth(true);
        grid.addColumn(b -> b.getStokTersedia() + " / " + b.getStokTotal()).setHeader("Stok").setAutoWidth(true);
        grid.addColumn(Buku::getKondisi).setHeader("Kondisi").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(b -> {
            com.vaadin.flow.component.button.Button edit = new com.vaadin.flow.component.button.Button("Edit", e -> isiFormUntukEdit(b));
            edit.addClassName("btn-ghost");
            com.vaadin.flow.component.button.Button hapus = new com.vaadin.flow.component.button.Button("Hapus", e -> konfirmasiHapus(b));
            hapus.addClassName("admin-danger-btn");
            HorizontalLayout row = new HorizontalLayout(edit, hapus);
            row.addClassName("admin-actions");
            return row;
        })).setHeader("Aksi").setAutoWidth(true);

        HorizontalLayout header = ViewUtil.sectionHeader("Daftar Koleksi Buku", 0);
        VerticalLayout wrapper = new VerticalLayout(header, grid);
        wrapper.setSizeFull();
        wrapper.setPadding(false);
        this.gridHeader = header;
        return wrapper;
    }

    private void refreshKategori() {
        List<Kategori> list = kategoriDao.findAll();
        fKategori.setItems(list);
        if (list.isEmpty()) {
            Notification n = Notification.show("Belum ada kategori. Tambah kategori terlebih dahulu.");
            n.addThemeVariants(NotificationVariant.LUMO_WARNING);
        }
    }

    private void refreshGrid() {
        List<Buku> items = bukuDao.findAll();
        grid.setItems(items);
        if (gridHeader != null) ViewUtil.updateSectionCount(gridHeader, items.size());
    }

    private void isiFormUntukEdit(Buku b) {
        bukuEdit = b;
        formTitle.setText("Edit Buku");
        btnSimpan.setText("Simpan Perubahan");
        btnBatal.setVisible(true);

        fKategori.getListDataView().getItems()
                .filter(k -> k.getIdKategori() == b.getIdKategori())
                .findFirst().ifPresent(fKategori::setValue);
        fJudul.setValue(nullSafe(b.getJudul()));
        fPenulis.setValue(nullSafe(b.getPenulis()));
        fPenerbit.setValue(nullSafe(b.getPenerbit()));
        fTahunTerbit.setValue(b.getTahunTerbit());
        fIsbn.setValue(nullSafe(b.getIsbn()));
        fRak.setValue(nullSafe(b.getRak()));
        fStokTotal.setValue(b.getStokTotal());
        fKondisi.setValue(b.getKondisi() == null ? "Aktif" : b.getKondisi());

        String url = b.getCover() != null ? fileUploadUtil.urlPublik(b.getCover(), SUBFOLDER) : null;
        if (url != null) {
            coverPreview.setSrc(url);
            coverPreview.setVisible(true);
        } else {
            coverPreview.setVisible(false);
        }
    }

    private void resetForm() {
        bukuEdit = null;
        formTitle.setText("Tambah Buku Baru");
        btnSimpan.setText("Tambah Buku");
        btnBatal.setVisible(false);

        fKategori.clear();
        fJudul.clear();
        fPenulis.clear();
        fPenerbit.clear();
        fTahunTerbit.clear();
        fIsbn.clear();
        fRak.clear();
        fStokTotal.setValue(1);
        fKondisi.setValue("Aktif");
        coverPreview.setVisible(false);
        coverUpload.clearFileList();
    }

    private void simpan(ClickEvent<com.vaadin.flow.component.button.Button> event) {
        if (fJudul.isEmpty() || fPenulis.isEmpty() || fKategori.isEmpty()) {
            Notification n = Notification.show("Kategori, judul, dan penulis wajib diisi.");
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        Buku buku = new Buku();
        buku.setIdKategori(fKategori.getValue().getIdKategori());
        buku.setIsbn(kosongJadiNull(fIsbn.getValue()));
        buku.setJudul(fJudul.getValue().trim());
        buku.setPenulis(fPenulis.getValue().trim());
        buku.setPenerbit(fPenerbit.getValue());
        buku.setRak(fRak.getValue());
        buku.setKondisi(fKondisi.getValue());
        buku.setTahunTerbit(fTahunTerbit.getValue());
        buku.setStokTotal(fStokTotal.getValue() == null ? 0 : fStokTotal.getValue());

        String namaCoverBaru = null;
        boolean adaFileBaru = coverBuffer.getFileName() != null && !coverBuffer.getFileName().isEmpty();
        if (adaFileBaru) {
            try {
                namaCoverBaru = fileUploadUtil.simpanFilePublik(coverBuffer.getInputStream(), coverBuffer.getFileName(), SUBFOLDER);
            } catch (IOException e) {
                Notification n = Notification.show("Gagal menyimpan file cover: " + e.getMessage());
                n.addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
        }

        boolean isEdit = bukuEdit != null;
        if (isEdit) {
            buku.setIdBuku(bukuEdit.getIdBuku());
            if (namaCoverBaru != null) {
                fileUploadUtil.hapusFilePublik(bukuEdit.getCover(), SUBFOLDER);
                buku.setCover(namaCoverBaru);
                bukuDao.update(buku, true);
            } else {
                bukuDao.update(buku, false);
            }
        } else {
            buku.setCover(namaCoverBaru);
            bukuDao.insert(buku);
        }

        Notification.show(isEdit ? "Perubahan buku disimpan." : "Buku baru ditambahkan.");
        resetForm();
        refreshGrid();
    }

    private void konfirmasiHapus(Buku b) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Hapus Buku");
        dialog.setText("Yakin hapus buku \"" + b.getJudul() + "\"?");
        dialog.setCancelable(true);
        dialog.setConfirmText("Hapus");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> hapus(b));
        dialog.open();
    }

    private void hapus(Buku b) {
        try {
            bukuDao.delete(b.getIdBuku());
            fileUploadUtil.hapusFilePublik(b.getCover(), SUBFOLDER);
            Notification.show("Buku dihapus.");
            refreshGrid();
        } catch (RuntimeException e) {
            // Setara catch (RuntimeException e) di BukuServlet asli -- FK constraint (masih ada riwayat peminjaman)
            Notification n = Notification.show("Buku tidak bisa dihapus karena masih memiliki riwayat peminjaman.");
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private String kosongJadiNull(String value) {
        return (value == null || value.trim().isEmpty()) ? null : value.trim();
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
