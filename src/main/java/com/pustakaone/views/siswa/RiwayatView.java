package com.pustakaone.views.siswa;
import com.pustakaone.dao.PeminjamanDao;
import com.pustakaone.dao.PengembalianDao;
import com.pustakaone.model.Peminjaman; import com.pustakaone.security.SessionService; import com.pustakaone.views.*; import com.vaadin.flow.component.button.Button; import com.vaadin.flow.component.grid.Grid; import com.vaadin.flow.component.orderedlayout.*; import com.vaadin.flow.router.*;
@Route(value="siswa/riwayat",layout=MainLayout.class) @PageTitle("Peminjaman Saya - PustakaOne")
public class RiwayatView extends VerticalLayout {
 private final PeminjamanDao dao;private final PengembalianDao kembali;private final SessionService s;private final Grid<Peminjaman> grid=new Grid<>(Peminjaman.class,false);
 public RiwayatView(PeminjamanDao dao,PengembalianDao kembali,SessionService s){
        addClassName("page-view");this.dao=dao;this.kembali=kembali;this.s=s;add(ViewUtil.title("Peminjaman Saya"));grid.addColumn(Peminjaman::getJudulBuku).setHeader("Buku");grid.addColumn(Peminjaman::getTanggalPinjam).setHeader("Dipinjam");grid.addColumn(Peminjaman::getJatuhTempo).setHeader("Jatuh Tempo");grid.addColumn(Peminjaman::getStatus).setHeader("Status");grid.addComponentColumn(p->new Button("Ajukan Kembali",e->ret(p))).setHeader("Aksi");add(grid);refresh();}
 private void ret(Peminjaman p){try{kembali.ajukanKembalikan(p.getIdPeminjaman(),s.getUser().getIdUser());refresh();ViewUtil.ok("Pengajuan pengembalian dikirim.");}catch(Exception e){ViewUtil.error(e.getMessage());}}
 private void refresh(){grid.setItems(dao.findByUser(s.getUser().getIdUser()));}
}
