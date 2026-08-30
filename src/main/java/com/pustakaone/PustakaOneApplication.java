package com.pustakaone;

import com.vaadin.flow.component.page.AppShellConfigurator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point pengganti deploy WAR ke Tomcat eksternal. Sekarang Tomcat
 * sudah embedded di dalam JAR ini (via spring-boot-starter), tinggal
 * dijalankan dengan: mvn spring-boot:run  (atau java -jar ....jar)
 * Tidak pakai @Theme custom dulu -- default Lumo theme bawaan Vaadin dipakai
 * apa adanya supaya tidak perlu file frontend/themes tambahan di fondasi ini.
 */
@SpringBootApplication
public class PustakaOneApplication  {

    public static void main(String[] args) {
        SpringApplication.run(PustakaOneApplication.class, args);
    }
}
