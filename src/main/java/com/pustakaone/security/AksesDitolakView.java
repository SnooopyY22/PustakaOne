package com.pustakaone.security;

import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Ditampilkan saat AccessControl memanggil rerouteToError(AksesDitolakException.class, ...).
 * Pengganti resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Anda tidak punya akses...") di RoleFilter lama.
 */
@AnonymousAllowed
public class AksesDitolakView extends VerticalLayout
        implements HasErrorParameter<AccessControl.AksesDitolakException> {

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<AccessControl.AksesDitolakException> parameter) {
        removeAll();
        add(new H2("403 - Akses Ditolak"));
        add(new Paragraph(parameter.getCustomMessage() != null
                ? parameter.getCustomMessage()
                : "Anda tidak punya akses ke halaman ini."));
        return 403;
    }
}
