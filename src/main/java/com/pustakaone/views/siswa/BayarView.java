package com.pustakaone.views.siswa;

import com.pustakaone.dao.EbookDao;
import com.pustakaone.dao.PembayaranDao;
import com.pustakaone.model.Ebook;
import com.pustakaone.security.SessionService;
import com.pustakaone.service.StorageService;
import com.pustakaone.views.MainLayout;
import com.pustakaone.views.ViewUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.Locale;

@Route(value = "siswa/bayar", layout = MainLayout.class)
@PageTitle("Pembayaran - PustakaOne")
public class BayarView extends VerticalLayout implements HasUrlParameter<Integer> {

    private static final String QRIS_IMAGE = "/assets/img/qris.png";
    private static final String BANK_NAME = "BCA";
    private static final String BANK_ACCOUNT = "1234567890";
    private static final String BANK_ACCOUNT_NAME = "PustakaOne Demo";

    private final EbookDao ebookDao;
    private final PembayaranDao bayar;
    private final SessionService session;
    private final StorageService storage;

    private final MemoryBuffer buffer = new MemoryBuffer();
    private final Select<String> metode = new Select<>();

    private Ebook ebook;

    public BayarView(
            EbookDao ebookDao,
            PembayaranDao bayar,
            SessionService session,
            StorageService storage
    ) {
        this.ebookDao = ebookDao;
        this.bayar = bayar;
        this.session = session;
        this.storage = storage;
        addClassName("page-view");
        setSpacing(true);
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer id) {
        removeAll();

        ebook = id == null ? null : ebookDao.findById(id);
        if (ebook == null) {
            add(new H2("E-Book tidak ditemukan"), new Paragraph("Data e-book yang ingin dibayar tidak tersedia."));
            return;
        }

        metode.setLabel("Metode Pembayaran");
        metode.setItems("QRIS", "Transfer Bank");
        metode.setValue("QRIS");
        metode.setWidth("320px");

        Div qris = buildQrisPanel();
        Div bank = buildBankPanel();

        metode.addValueChangeListener(eventValue -> {
            boolean isQris = "QRIS".equals(eventValue.getValue());
            qris.setVisible(isQris);
            bank.setVisible(!isQris);
        });

        Upload upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/jpg", "image/webp");
        upload.setMaxFiles(1);
        upload.setDropLabel(new Paragraph("Tarik gambar bukti pembayaran ke sini"));

        Button submit = new Button("Kirim Bukti Pembayaran", eventSubmit -> submit());
        submit.addClassName("btn-primary-soft");

        add(
                new H2("Pembayaran: " + ebook.getJudul()),
                new Paragraph("Total: Rp " + formatRupiah(ebook.getHarga())),
                metode,
                qris,
                bank,
                new H3("Upload Bukti Pembayaran"),
                upload,
                submit
        );
    }

    private Div buildQrisPanel() {
        Image image = new Image(QRIS_IMAGE, "QRIS PustakaOne Demo");
        image.setWidth("320px");
        image.setHeight("320px");
        image.getStyle()
                .set("object-fit", "contain")
                .set("border-radius", "12px")
                .set("border", "1px solid #dfe7ef");

        Div panel = new Div(
                new H3("QRIS"),
                new Paragraph("Scan QRIS demo di bawah ini untuk simulasi pembayaran."),
                image,
                new Paragraph("Catatan: QRIS ini hanya contoh untuk pengujian aplikasi.")
        );
        panel.getStyle()
                .set("padding", "20px")
                .set("border", "1px solid #dfe7ef")
                .set("border-radius", "16px")
                .set("max-width", "380px");

        return panel;
    }

    private Div buildBankPanel() {
        VerticalLayout detail = new VerticalLayout(
                new H3("Transfer Bank"),
                new Paragraph("Bank: " + BANK_NAME),
                new Paragraph("No. Rekening: " + BANK_ACCOUNT),
                new Paragraph("a.n.: " + BANK_ACCOUNT_NAME),
                new Paragraph("Nomor rekening di atas hanya contoh untuk demo.")
        );
        detail.setPadding(false);

        Div panel = new Div(detail);
        panel.setVisible(false);
        panel.getStyle()
                .set("padding", "20px")
                .set("border", "1px solid #dfe7ef")
                .set("border-radius", "16px")
                .set("max-width", "500px");

        return panel;
    }

    private void submit() {
        try {
            if (ebook == null) {
                ViewUtil.error("E-Book tidak ditemukan.");
                return;
            }

            if (buffer.getFileName() == null || buffer.getFileName().isBlank()) {
                ViewUtil.error("Bukti pembayaran wajib diupload.");
                return;
            }

            String name = storage.savePublic(
                    new com.pustakaone.util.UploadMultipartFile(buffer),
                    "bukti-bayar"
            );

            bayar.ajukan(
                    session.getUser().getIdUser(),
                    ebook.getIdEbook(),
                    metode.getValue(),
                    ebook.getHarga(),
                    name
            );

            ViewUtil.ok("Pembayaran dikirim, menunggu verifikasi.");
            getUI().ifPresent(ui -> ui.navigate(EbookDetailView.class, ebook.getIdEbook()));
        } catch (Exception e) {
            ViewUtil.error(e.getMessage() == null ? "Gagal mengirim pembayaran." : e.getMessage());
        }
    }

    private String formatRupiah(double value) {
        return String.format(Locale.forLanguageTag("id-ID"), "%,.0f", value);
    }
}
