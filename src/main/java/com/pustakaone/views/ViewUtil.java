package com.pustakaone.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

public final class ViewUtil {
    private ViewUtil() {}

    public static H2 title(String text) { return new H2(text); }

    public static void ok(String text) {
        Notification n = Notification.show(text); n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    public static void error(String text) {
        Notification n = Notification.show(text); n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    public static HorizontalLayout actions(Button... buttons) { return new HorizontalLayout(buttons); }

    /** Header baris "Judul Section .......... jumlah item" dipakai di atas grid buku/ebook. */
    public static HorizontalLayout sectionHeader(String text, int count) {
        H3 h = new H3(text);
        Span badge = new Span();
        badge.addClassName("section-count");
        badge.setId("section-count-badge");
        HorizontalLayout row = new HorizontalLayout(h, badge);
        row.addClassName("section-header");
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        updateSectionCount(row, count);
        return row;
    }

    /** Update angka jumlah item pada header yang dibuat lewat {@link #sectionHeader}. */
    public static void updateSectionCount(HorizontalLayout row, int count) {
        row.getChildren()
                .filter(c -> c instanceof Span)
                .map(c -> (Span) c)
                .findFirst()
                .ifPresent(badge -> badge.setText(count + (count == 1 ? " item" : " item")));
    }

    /** Wadah grid responsif untuk kumpulan kartu buku/ebook. */
    public static Div bookGrid() {
        Div grid = new Div();
        grid.addClassName("book-grid");
        return grid;
    }

    /** Tampilan kosong yang ramah, dipakai saat grid/daftar tidak ada isinya. */
    public static VerticalLayout emptyState(String message) {
        Icon icon = new Icon(VaadinIcon.SEARCH_MINUS);
        icon.addClassName("empty-state-icon");
        Span strong = new Span("Belum ada data");
        Paragraph p = new Paragraph(message);
        p.getStyle().set("margin", "0");
        VerticalLayout box = new VerticalLayout(icon, strong, p);
        box.addClassName("empty-state");
        box.setAlignItems(FlexComponent.Alignment.CENTER);
        return box;
    }

    /** Bangun elemen cover (gambar asli, atau fallback inisial judul jika belum ada cover). */
    public static Component coverImage(String url, String judul) {
        Div wrap = new Div();
        wrap.addClassName("book-cover-wrap");
        if (url != null && !url.isBlank()) {
            Image img = new Image(url, judul);
            wrap.add(img);
        } else {
            Div fallback = new Div();
            fallback.addClassName("book-cover-fallback");
            fallback.setText(initials(judul));
            wrap.add(fallback);
        }
        return wrap;
    }

    public static Span badge(String text, String variant) {
        Span s = new Span(text);
        s.addClassName("book-badge");
        if (variant != null) s.addClassName(variant);
        return s;
    }

    private static String initials(String judul) {
        if (judul == null || judul.isBlank()) return "?";
        String[] words = judul.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, words.length); i++) {
            if (!words[i].isEmpty()) sb.append(Character.toUpperCase(words[i].charAt(0)));
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }
}
