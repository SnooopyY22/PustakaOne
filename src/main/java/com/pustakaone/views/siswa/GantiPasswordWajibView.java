package com.pustakaone.views.siswa;
import com.pustakaone.dao.UserDao; import com.pustakaone.security.SessionService; import com.pustakaone.util.PasswordUtil; import com.pustakaone.views.*; import com.vaadin.flow.component.button.Button; import com.vaadin.flow.component.textfield.PasswordField; import com.vaadin.flow.component.orderedlayout.*; import com.vaadin.flow.router.*;
@Route(value="siswa/ganti-password-wajib",layout=MainLayout.class) @PageTitle("Ganti Password - PustakaOne")
public class GantiPasswordWajibView extends VerticalLayout {
 public GantiPasswordWajibView(UserDao dao,SessionService s){
        addClassName("page-view");PasswordField a=new PasswordField("Password Baru"),b=new PasswordField("Konfirmasi Password");Button save=new Button("Simpan & Lanjutkan",e->{if(a.isEmpty()||!a.getValue().equals(b.getValue())){ViewUtil.error("Password tidak cocok.");return;}dao.updatePasswordDanClearFlag(s.getUser().getIdUser(),PasswordUtil.hash(a.getValue()));s.getUser().setWajibGantiPassword(false);getUI().ifPresent(ui->ui.navigate(SiswaDashboardView.class));});add(ViewUtil.title("Ganti Password Wajib"),a,b,save);}
}
