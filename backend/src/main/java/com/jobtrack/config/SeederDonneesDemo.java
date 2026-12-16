package com.jobtrack.config;

import javax.sql.DataSource;
import liquibase.integration.spring.SpringLiquibase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ResourceLoader;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Insère les données de démonstration avec Liquibase.
 *
 * Liquibase est lancé ici, et non par l'auto-configuration de Spring : celle-ci l'exécuterait AVANT
 * Hibernate, qui (en create-drop) recréerait ensuite les tables vides.
 *
 * Moment choisi : une fois tous les beans créés (donc les tables recréées par Hibernate), mais AVANT
 * le démarrage du serveur web. Lancé après (ApplicationRunner), une requête arrivée entre-temps
 * (un onglet resté ouvert) créait l'utilisateur de démo et la précondition sautait tout le seed.
 *
 * Désactivable avec la variable d'environnement SEED=false.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class SeederDonneesDemo implements SmartInitializingSingleton {

    private static final Logger LOG = LoggerFactory.getLogger(SeederDonneesDemo.class);

    private final DataSource dataSource;
    private final ResourceLoader resourceLoader;
    private final String changelog;

    public SeederDonneesDemo(
            DataSource dataSource, ResourceLoader resourceLoader, @Value("${app.seed.changelog}") String changelog) {
        this.dataSource = dataSource;
        this.resourceLoader = resourceLoader;
        this.changelog = changelog;
    }

    @Override
    public void afterSingletonsInstantiated() {
        libererVerrouOrphelin();
        SpringLiquibase liquibase = new SpringLiquibase();
        liquibase.setDataSource(dataSource);
        liquibase.setResourceLoader(resourceLoader);
        liquibase.setChangeLog(changelog);
        try {
            liquibase.afterPropertiesSet();
        } catch (Exception e) {
            throw new IllegalStateException("Échec du chargement des données de démonstration", e);
        }
    }

    /**
     * Si l'application a été arrêtée pendant le seed, Liquibase laisse son verrou pris et le
     * démarrage suivant attend 5 minutes. L'application tourne en une seule instance : un verrou
     * présent au démarrage est forcément orphelin, on le libère.
     */
    private void libererVerrouOrphelin() {
        try {
            int liberes = new JdbcTemplate(dataSource).update(
                    "UPDATE DATABASECHANGELOGLOCK SET LOCKED = FALSE, LOCKGRANTED = NULL, LOCKEDBY = NULL WHERE LOCKED = TRUE");
            if (liberes > 0) {
                LOG.warn("Verrou Liquibase orphelin libéré (arrêt pendant un précédent seed).");
            }
        } catch (DataAccessException tableAbsente) {
            // Premier démarrage : Liquibase n'a pas encore créé sa table de verrou.
        }
    }
}
