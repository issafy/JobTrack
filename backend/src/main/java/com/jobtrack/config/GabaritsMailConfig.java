package com.jobtrack.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Gabarits des e-mails envoyés par l'API : src/main/resources/mails/.
 * *.html en mode HTML (valeurs échappées), *.txt en mode texte (version lue par les messageries sans HTML).
 */
@Configuration
public class GabaritsMailConfig {

    @Bean
    TemplateEngine gabaritsMail() {
        TemplateEngine moteur = new TemplateEngine();
        moteur.addTemplateResolver(resolveur(TemplateMode.HTML, "*.html", 1));
        moteur.addTemplateResolver(resolveur(TemplateMode.TEXT, "*.txt", 2));
        return moteur;
    }

    private static ClassLoaderTemplateResolver resolveur(TemplateMode mode, String motif, int ordre) {
        ClassLoaderTemplateResolver r = new ClassLoaderTemplateResolver();
        r.setPrefix("mails/");
        r.setTemplateMode(mode);
        r.getResolvablePatternSpec().addPattern(motif);
        r.setCharacterEncoding("UTF-8");
        r.setCheckExistence(true);
        r.setOrder(ordre);
        return r;
    }
}
