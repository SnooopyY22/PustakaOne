package com.pustakaone.views.siswa;
import com.pustakaone.dao.UserDao; import com.pustakaone.model.User; import com.pustakaone.security.SessionService; import com.pustakaone.util.PasswordUtil; import com.pustakaone.views.*; import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.textfield.*; import com.vaadin.flow.component.orderedlayout.*; import com.vaadin.flow.router.*;
@Route(value="siswa/profil",layout=MainLayout.class) @PageTitle("Profil - PustakaOne")
public class ProfilView extends VerticalLayout {
 public ProfilView(UserDao dao,SessionService s){
        addClassName("page-view");User u=dao.findById(s.getUser().getIdUser());TextField nama=new TextField("Nama");nama.setValue(n(u.getNamaLengkap()));nama.setReadOnly(true);TextField hp=new TextField("No HP");hp.setValue(n(u.getNoHp()));TextField email=new TextField("Email");email.setValue(n(u.getEmail()));Button save=new Button("Simpan Kontak",e->{dao.updateKontak(u.getIdUser(),hp.getValue(),email.getValue());ViewUtil.ok("Profil diperbarui.");});PasswordField p1=new PasswordField("Password Baru"),p2=new PasswordField("Konfirmasi");Button pass=new Button("Ganti Password",e->{if(p1.isEmpty()||!p1.getValue().equals(p2.getValue())){ViewUtil.error("Password tidak cocok.");return;}dao.updatePassword(u.getIdUser(),PasswordUtil.hash(p1.getValue()));ViewUtil.ok("Password diperbarui.");p1.clear();p2.clear();});add(ViewUtil.title("Profil"),nama,hp,email,save,new Hr(),p1,p2,pass);}
 private String n(String x){return x==null?"":x;}
}
