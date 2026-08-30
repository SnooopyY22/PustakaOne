package com.pustakaone.views.siswa;
import com.pustakaone.dao.NotifikasiDao; import com.pustakaone.model.Notifikasi; import com.pustakaone.security.SessionService; import com.pustakaone.views.*; import com.vaadin.flow.component.grid.Grid; import com.vaadin.flow.component.orderedlayout.*; import com.vaadin.flow.router.*;
@Route(value="siswa/notifikasi",layout=MainLayout.class) @PageTitle("Notifikasi - PustakaOne")
public class NotifikasiView extends VerticalLayout {
 public NotifikasiView(NotifikasiDao dao,SessionService s){
        addClassName("page-view");int id=s.getUser().getIdUser();dao.cekJatuhTempoDanTerlambat(id);dao.tandaiSemuaDibaca(id);add(ViewUtil.title("Notifikasi"));Grid<Notifikasi> g=new Grid<>(Notifikasi.class,false);g.addColumn(Notifikasi::getCreatedAt).setHeader("Waktu");g.addColumn(Notifikasi::getTipe).setHeader("Tipe");g.addColumn(Notifikasi::getPesan).setHeader("Pesan");g.setItems(dao.findByUser(id));add(g);}
}
