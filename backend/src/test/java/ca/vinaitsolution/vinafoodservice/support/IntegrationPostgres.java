package ca.vinaitsolution.vinafoodservice.support;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

import javax.sql.DataSource;
import java.nio.file.Path;

/**
 * Base des tests d'intégration : un PostgreSQL 17 réel (jamais H2), partagé par toutes les classes pour que Spring réutilise
 * un seul contexte. Comme en production, Liquibase migre avec le propriétaire et l'API se connecte avec
 * {@code vinafood_application}, soumis à la RLS. Chaque test crée ses données dans un tenant qui lui est propre.
 * <p>
 * Étiquette {@code integration} (héritée) : la suite d'intégration se lance seule, {@code ./mvnw verify -Pintegration} (ADR 0166).
 */
@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationPostgres {

    public static final String ROLE_APPLICATION = "vinafood_application";
    private static final Path ROLES = Path.of("..", "docker", "postgres", "initdb", "01-roles-applicatifs.sql");
    public static final PostgreSQLContainer POSTGRES = demarrer();
    /**
     * Connexions du propriétaire mises en commun : chaque ouverture paie une authentification SCRAM, et la préparation d'un jeton
     * en fait une par permission ; sans pool, un scénario BDD passait l'essentiel de ses 45 s à se connecter (ADR 0166).
     */
    private static final DataSource PROPRIETAIRE = poolProprietaire();

    @Autowired
    protected MockMvc mvc;

    /** Tenants des jetons fabriqués avant les migrations (champs de la classe de test) : inscrits avant chaque test. */
    @BeforeEach
    void inscrireLesTenantsDesJetons() {
        Jetons.inscrireEnAttente();
    }

    /** Connexion du propriétaire (superutilisateur du conteneur, hors RLS) : vérifier ce que l'API ne peut pas lire. */
    protected static JdbcClient proprietaire() {
        return JdbcClient.create(PROPRIETAIRE);
    }

    @DynamicPropertySource
    static void baseDeDonnees(DynamicPropertyRegistry registre) {
        registre.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registre.add("spring.datasource.username", () -> ROLE_APPLICATION);
        registre.add("spring.datasource.password", () -> ROLE_APPLICATION);
        registre.add("spring.liquibase.user", POSTGRES::getUsername);
        registre.add("spring.liquibase.password", POSTGRES::getPassword);
    }

    private static PostgreSQLContainer demarrer() {
        PostgreSQLContainer conteneur = new PostgreSQLContainer("postgres:17")
                .withCopyFileToContainer(MountableFile.forHostPath(ROLES),
                        "/docker-entrypoint-initdb.d/01-roles-applicatifs.sql");
        conteneur.start();
        return conteneur;
    }

    private static DataSource poolProprietaire() {
        HikariConfig configuration = new HikariConfig();
        configuration.setJdbcUrl(POSTGRES.getJdbcUrl());
        configuration.setUsername(POSTGRES.getUsername());
        configuration.setPassword(POSTGRES.getPassword());
        configuration.setMaximumPoolSize(4);
        configuration.setPoolName("proprietaire-essai");
        return new HikariDataSource(configuration);
    }
}
