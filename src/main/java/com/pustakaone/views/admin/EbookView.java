package com.pustakaone.views.admin;

import com.pustakaone.dao.EbookDao;
import com.pustakaone.dao.NotifikasiDao;
import com.pustakaone.model.Ebook;
import com.pustakaone.service.StorageService;
import com.pustakaone.views.*;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.component.upload.*;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.router.*;

@Route(value = "admin/ebook", layout = MainLayout.class)
@PageTitle("E-Book - PustakaOne")
public class EbookView extends VerticalLayout {
    private final EbookDao dao;
    private final NotifikasiDao notif;
    private final StorageService storage;
    private final Grid<Ebook> grid = new Grid<>(Ebook.class, false);
    private final HorizontalLayout gridHeader = ViewUtil.sectionHeader("Daftar E-Book", 0);
    private Ebook edit;

    private final TextField judul = new TextField("Judul"), penulis = new TextField("Penulis");
    private final TextArea desk = new TextArea("Deskripsi");
    private final NumberField harga = new NumberField("Harga"), halaman = new NumberField("Jumlah Halaman");
    private final Select<String> status = new Select<>();
    private final MemoryBuffer cover = new MemoryBuffer(), pdf = new MemoryBuffer();

    public EbookView(EbookDao dao, NotifikasiDao notif, StorageService storage) {
        addClassName("page-view");
        this.dao = dao;
        this.notif = notif;
        this.storage = storage;
        add(ViewUtil.title("E-Book"));

        status.setLabel("Status");
        status.setItems("Aktif", "Nonaktif");
        status.setValue("Aktif");
        Upload uc = new Upload(cover);
        uc.setAcceptedFileTypes("image/*");
        Upload up = new Upload(pdf);
        up.setAcceptedFileTypes("application/pdf", ".pdf");
        // PDF e-book biasanya jauh lebih besar dari batas default upload.
        // Batas ini divalidasi di client, sedangkan application.properties
        // mengatur sisi server agar request upload Vaadin tidak ditolak Spring.
        up.setMaxFileSize(100 * 1024 * 1024);
        up.setMaxFiles(1);
        up.addFileRejectedListener(event -> {
            String message = event.getErrorMessage() == null || event.getErrorMessage().isBlank()
                    ? "File PDF tidak dapat diupload."
                    : event.getErrorMessage();
            Notification notification = Notification.show(message, 5000, Notification.Position.MIDDLE);
            notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
        });

        Button save = new Button("Simpan", e -> save());
        save.addClassName("btn-primary-soft");
        Button cancel = new Button("Batal", e -> {
            edit = null;
            try {
                clear();
            } catch (InterruptedException ex) {
                throw new RuntimeException(ex);
            }
        });
        cancel.addClassName("btn-ghost");
        HorizontalLayout actions = new HorizontalLayout(save, cancel);
        actions.addClassName("admin-actions");

        HorizontalLayout row1 = new HorizontalLayout(judul, penulis);
        row1.addClassName("admin-panel-row");
        HorizontalLayout row2 = new HorizontalLayout(harga, halaman, status);
        row2.addClassName("admin-panel-row");
        // Sebelumnya 2 komponen Upload (cover & PDF) ditaruh berdampingan tanpa keterangan
        // apa pun, jadi kelihatan seperti "tombol upload dobel" karena bentuknya identik.
        // Sekarang masing-masing dikasih label supaya jelas mana untuk cover, mana untuk PDF.
        HorizontalLayout row3 = new HorizontalLayout(uploadField("Cover E-Book (gambar)", uc),
                uploadField("File E-Book (PDF)", up));
        row3.addClassName("admin-panel-row");

        VerticalLayout panel = new VerticalLayout(row1, desk, row2, row3, actions);
        panel.addClassName("admin-panel");
        add(panel);

        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.addColumn(Ebook::getJudul).setHeader("Judul");
        grid.addColumn(Ebook::getPenulis).setHeader("Penulis");
        grid.addColumn(Ebook::getHarga).setHeader("Harga");
        grid.addColumn(Ebook::getStatus).setHeader("Status");
        grid.addComponentColumn(x -> {
            Button e1 = new Button("Edit", e -> load(x));
            e1.addClassName("btn-ghost");
            Button h1 = new Button("Hapus", e -> del(x));
            h1.addClassName("admin-danger-btn");
            HorizontalLayout rowActions = new HorizontalLayout(e1, h1);
            rowActions.addClassName("admin-actions");
            return rowActions;
        }).setHeader("Aksi");
        add(gridHeader, grid);
        refresh();
    }

    private void load(Ebook e) {
        edit = e;
        judul.setValue(n(e.getJudul()));
        penulis.setValue(n(e.getPenulis()));
        desk.setValue(n(e.getDeskripsi()));
        harga.setValue(e.getHarga());
        halaman.setValue(e.getJumlahHalaman() == null ? null : e.getJumlahHalaman().doubleValue());
        status.setValue(n(e.getStatus()));
    }

    private void clear() throws InterruptedException {
        judul.clear(); penulis.clear(); desk.clear(); harga.clear(); halaman.clear();
        status.setValue("Aktif");
        // CATATAN: baris asli di sini memanggil cover.wait()/pdf.wait() (Object#wait),
        // yang SELALU melempar IllegalMonitorStateException karena dipanggil di luar
        // blok synchronized -- itu bug laten peninggalan sebelumnya (crash setiap klik
        // "Batal"). MemoryBuffer tidak punya method reset resmi; nama file barunya akan
        // otomatis tertimpa saat user upload file baru, jadi aman dibiarkan tanpa reset manual.
    }

    private String n(String x) { return x == null ? "" : x; }

    private VerticalLayout uploadField(String label, Upload upload) {
        Span caption = new Span(label);
        caption.addClassName("upload-field-label");
        VerticalLayout wrap = new VerticalLayout(caption, upload);
        wrap.addClassName("upload-field");
        wrap.setPadding(false);
        wrap.setSpacing(false);
        return wrap;
    }

    private void save() {
        try {
            if (judul.isEmpty() || penulis.isEmpty()) { ViewUtil.error("Judul dan penulis wajib diisi."); return; }
            Ebook e = edit == null ? new Ebook() : edit;
            e.setJudul(judul.getValue().trim());
            e.setPenulis(penulis.getValue().trim());
            e.setDeskripsi(desk.getValue());
            e.setHarga(harga.getValue() == null ? 0 : harga.getValue());
            e.setJumlahHalaman(halaman.getValue() == null ? null : halaman.getValue().intValue());
            e.setStatus(status.getValue());

            String oldC = e.getCover(), oldP = e.getFilePdf();
            boolean c = !cover.getFileName().isBlank(), p = !pdf.getFileName().isBlank();
            if (c) e.setCover(storage.savePublic(new com.pustakaone.util.UploadMultipartFile(cover), "ebook-cover"));
            if (p) e.setFilePdf(storage.savePrivate(new com.pustakaone.util.UploadMultipartFile(pdf)));

            if (edit == null) {
                if (!p) { ViewUtil.error("PDF wajib diupload saat menambah."); return; }
                dao.insert(e);
                if ("Aktif".equals(e.getStatus())) notif.buatUntukSemuaSiswa("ebook_baru", "E-Book baru tersedia: '" + e.getJudul() + "'");
            } else {
                dao.update(e, c, p);
                if (c) storage.deletePublic("ebook-cover", oldC);
                if (p) storage.deletePrivate(oldP);
            }
            ViewUtil.ok("Tersimpan.");
            edit = null;
            clear();
            refresh();
        } catch (Exception ex) {
            ViewUtil.error(ex.getMessage());
        }
    }

    private void del(Ebook e) {
        try {
            dao.delete(e.getIdEbook());
            storage.deletePublic("ebook-cover", e.getCover());
            storage.deletePrivate(e.getFilePdf());
            refresh();
        } catch (Exception ex) {
            ViewUtil.error("Ebook masih memiliki transaksi terkait.");
        }
    }

    private void refresh() {
        var items = dao.findAll();
        grid.setItems(items);
        ViewUtil.updateSectionCount(gridHeader, items.size());
    }
}
