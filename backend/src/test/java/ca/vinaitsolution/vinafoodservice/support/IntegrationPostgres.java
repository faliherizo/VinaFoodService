package ca.vinaitsolution.vinafoodservice.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

import java.nio.file.Path;

/**
 * Base des tests d'intégration : un PostgreSQL 17 réel (jamais H2), partagé par toutes les classes pour que Spring réutilise
 * un seul contexte. Comme en production, Liquibase migre avec le propriétaire et l'API se connecte avec
 * {@code vinafood_application}, soumis à la RLS. Chaque test crée ses données dans un tenant qui lui est propre.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationPostgres {

    public static final String ROLE_APPLICATION = "vinafood_application";
    private static final Path ROLES = Path.of("..", "docker", "postgres", "initdb", "01-roles-applicatifs.sql");
    public static final PostgreSQLContainer POSTGRES = demarrer();

    @Autowired
    protected MockMvc mvc;

    /** Tenants des jetons fabriqués avant les migrations (champs de la classe de test) : inscrits avant chaque test. */
    @BeforeEach
    void inscrireLesTenantsDesJetons() {
        Jetons.inscrireEnAttente();
    }

    /** Connexion du propriétaire (superutilisateur du conteneur, hors RLS) : vérifier ce que l'API ne peut pas lire. */
    protected static JdbcClient proprietaire() {
        return JdbcClient.create(new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword()));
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
}
