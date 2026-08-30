package com.pustakaone.views.siswa;

import com.pustakaone.dao.AksesEbookDao;
import com.pustakaone.dao.EbookDao;
import com.pustakaone.model.Ebook;
import com.pustakaone.security.SessionService;
import com.pustakaone.service.StorageService;
import com.pustakaone.views.MainLayout;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.IFrame;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.StreamRegistration;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.server.VaadinSession;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;

@Route(value = "siswa/baca-ebook", layout = MainLayout.class)
@PageTitle("Baca E-Book - PustakaOne")
public class BacaEbookView extends VerticalLayout implements HasUrlParameter<Integer> {

    private final EbookDao dao;
    private final AksesEbookDao access;
    private final SessionService session;
    private final StorageService storage;

    private StreamRegistration pdfRegistration;

    public BacaEbookView(
            EbookDao dao,
            AksesEbookDao access,
            SessionService session,
            StorageService storage) {
        this.dao = dao;
        this.access = access;
        this.session = session;
        this.storage = storage;
        addClassName("page-view");
        setSizeFull();
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer id) {
        unregisterPdfResource();
        removeAll();

        if (id == null) {
            add(new Paragraph("Ebook tidak ditemukan."));
            return;
        }

        if (session.getUser() == null) {
            add(new H2("Sesi login berakhir"),
                    new Paragraph("Silakan login kembali untuk membaca ebook."));
            return;
        }

        Ebook ebook = dao.findById(id);
        if (ebook == null) {
            add(new H2("Ebook tidak ditemukan."));
            return;
        }

        if (!access.hasAccess(session.getUser().getIdUser(), id)) {
            add(new H2("Akses ditolak"),
                    new Paragraph("Kamu belum memiliki akses ke ebook ini."));
            return;
        }

        if (ebook.getFilePdf() == null || ebook.getFilePdf().isBlank()) {
            add(new H2("File PDF tidak tersedia"),
                    new Paragraph("File PDF untuk ebook ini belum tersedia."));
            return;
        }

        byte[] pdfData = storage.readPrivate(ebook.getFilePdf());
        if (pdfData == null || pdfData.length == 0) {
            add(new H2("File PDF tidak ditemukan"),
                    new Paragraph("File PDF tidak ditemukan di folder penyimpanan."));
            return;
        }

        try {
            String safeFileName = createSafeFileName(ebook.getJudul());

            StreamResource resource = new StreamResource(
                    safeFileName,
                    () -> new ByteArrayInputStream(pdfData));
            resource.setContentType("application/pdf");
            resource.setCacheTime(0);
            resource.setHeader(
                    "Content-Disposition",
                    "inline; filename=\"" + safeFileName + "\"");
            resource.setHeader("X-Content-Type-Options", "nosniff");

            pdfRegistration = VaadinSession.getCurrent()
                    .getResourceRegistry()
                    .registerResource(resource);

            URI resourceUri = pdfRegistration.getResourceUri();
            String pdfUrl = resourceUri.toString();

            H2 title = new H2(ebook.getJudul());
            title.addClassName("ebook-reader-title");

            Anchor open = new Anchor(resourceUri.toString(), "Buka PDF di tab baru");
            open.setTarget("_blank");
            open.addClassName("btn-ghost");

            IFrame frame = new IFrame(pdfUrl);
            frame.setWidth("100%");
            frame.setHeight("750px");
            frame.getStyle().set("border", "1px solid var(--lumo-contrast-10pct)");
            frame.getStyle().set("border-radius", "12px");

            add(title, open, frame);
            expand(frame);
        } catch (Exception ex) {
            Notification notification = Notification.show(
                    "PDF gagal dibuka: " + safeMessage(ex),
                    5000,
                    Notification.Position.MIDDLE);
            notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
            add(new H2("PDF gagal dibuka"),
                    new Paragraph("Terjadi kesalahan saat menyiapkan file PDF."));
        }
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        unregisterPdfResource();
        super.onDetach(detachEvent);
    }

    private void unregisterPdfResource() {
        if (pdfRegistration != null) {
            try {
                pdfRegistration.unregister();
            } catch (Exception ignored) {
                // Resource mungkin sudah dihapus oleh Vaadin saat sesi berakhir.
            } finally {
                pdfRegistration = null;
            }
        }
    }

    private String createSafeFileName(String title) {
        String value = title == null ? "ebook" : title.trim();
        if (value.isBlank()) {
            value = "ebook";
        }

        value = value.replaceAll("[^a-zA-Z0-9._-]+", "_");
        value = value.replaceAll("_+", "_");

        if (value.length() > 100) {
            value = value.substring(0, 100);
        }

        return value + ".pdf";
    }

    private String safeMessage(Exception ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return "kesalahan tidak diketahui";
        }
        return new String(message.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }
}
