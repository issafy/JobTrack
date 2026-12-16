package com.jobtrack.config;

import org.apache.tomcat.util.net.SSLHostConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.tomcat.ConfigurableTomcatWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Profil « tls » : groupes d'échange de clés acceptés par le serveur HTTPS de l'API.
 *
 * Par défaut, uniquement X25519MLKEM768 : échange hybride post-quantique (X25519 + ML-KEM-768, FIPS 203),
 * qui protège les échanges enregistrés aujourd'hui contre un futur ordinateur quantique.
 * Il nécessite TLS 1.3 et une JVM 27+ (backend/Dockerfile) ; Caddy et OpenSSL 3.5+ le proposent.
 *
 * Réglé sur Tomcat seulement (et non par -Djdk.tls.namedGroups) : les connexions sortantes de l'API
 * (MySQL, SMTP, Keycloak) gardent les groupes classiques, que ces serveurs ne dépassent pas encore.
 * Spring Boot n'expose pas ce réglage : on complète la configuration SSL qu'il a construite.
 */
@Configuration
@Profile("tls")
public class TlsPostQuantiqueConfig {

    @Bean
    WebServerFactoryCustomizer<ConfigurableTomcatWebServerFactory> groupesTls(
            @Value("${app.tls.groups:X25519MLKEM768}") String groupes) {
        return fabrique -> fabrique.addConnectorCustomizers(connecteur -> {
            for (SSLHostConfig hote : connecteur.findSslHostConfigs()) {
                hote.setGroups(groupes);
            }
        });
    }
}
