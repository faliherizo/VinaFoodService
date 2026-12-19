package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.VinaFoodServiceApplication;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * VM-02b, ADR 0044, sur l'application réelle et un PostgreSQL 17 réel : un contexte {@code demo} hors des profils local et perf fait
 * échouer le démarrage avant que Liquibase ne touche la base — une base vierge le reste, sans même la table de suivi des migrations.
 * VM-06b, ADR 0058 : de même sans mandataires de confiance déclarés.
 */
@Tag("integration")
class GardeDemarrageIntegrationTest {

    /** Base vierge propre à cet essai, sur le conteneur partagé (le nom est fixe : aucune saisie n'entre dans l'instruction). */
    private static final String BASE = "garde_demarrage";

    private static String url() {
        return "jdbc:postgresql://" + IntegrationPostgres.POSTGRES.getHost() + ":" + IntegrationPostgres.POSTGRES.getMappedPort(5432)
                + "/" + BASE;
    }

    private static JdbcClient proprietaire(String url) {
        return JdbcClient.create(new DriverManagerDataSource(url, IntegrationPostgres.POSTGRES.getUsername(),
                IntegrationPostgres.POSTGRES.getPassword()));
    }

    @BeforeAll
    static void creerLaBaseVierge() {
        proprietaire(IntegrationPostgres.POSTGRES.getJdbcUrl()).sql("CREATE DATABASE " + BASE).update();
    }

    @Test
    void doitRefuserLeDemarrageAvantToutMigration() {
        // Arrange
        SpringApplicationBuilder application = new SpringApplicationBuilder(VinaFoodServiceApplication.class).web(WebApplicationType.NONE);
        // Arguments de ligne de commande : ils priment sur application.yml, comme une variable d'environnement en exploitation.
        // Le propriétaire de la base est fourni à Liquibase : sans la garde, la migration créerait bel et bien les tables.
        String utilisateur = IntegrationPostgres.POSTGRES.getUsername();
        String motDePasse = IntegrationPostgres.POSTGRES.getPassword();
        String[] arguments = {"--spring.datasource.url=" + url(), "--spring.datasource.username=" + utilisateur,
            "--spring.datasource.password=" + motDePasse, "--spring.liquibase.user=" + utilisateur,
            "--spring.liquibase.password=" + motDePasse, "--spring.liquibase.contexts=demo",
            "--VINAFOOD_MANDATAIRES_INTERNES=10[.]20[.]0[.][0-9]+"};

        // Act
        Throwable refus = catchThrowable(() -> application.run(arguments));

        // Assert
        assertThat(refus).rootCause().isInstanceOf(IllegalStateException.class).hasMessageContaining("« demo » refusé");
        assertThat(proprietaire(url()).sql("SELECT count(*) FROM information_schema.tables WHERE table_schema NOT IN "
                + "('pg_catalog', 'information_schema')").query(Long.class).single()).isZero();
    }

    @Test
    void doitRefuserLeDemarrageSansMandatairesDeConfianceAvantToutMigration() {
        // Arrange
        SpringApplicationBuilder application = new SpringApplicationBuilder(VinaFoodServiceApplication.class).web(WebApplicationType.NONE);
        String utilisateur = IntegrationPostgres.POSTGRES.getUsername();
        String motDePasse = IntegrationPostgres.POSTGRES.getPassword();
        String[] arguments = {"--spring.datasource.url=" + url(), "--spring.datasource.username=" + utilisateur,
            "--spring.datasource.password=" + motDePasse, "--spring.liquibase.user=" + utilisateur,
            "--spring.liquibase.password=" + motDePasse, "--spring.liquibase.contexts=production"};

        // Act
        Throwable refus = catchThrowable(() -> application.run(arguments));

        // Assert
        assertThat(refus).rootCause().isInstanceOf(IllegalStateException.class).hasMessageContaining("VINAFOOD_MANDATAIRES_INTERNES");
        assertThat(proprietaire(url()).sql("SELECT count(*) FROM information_schema.tables WHERE table_schema NOT IN "
                + "('pg_catalog', 'information_schema')").query(Long.class).single()).isZero();
    }
}
