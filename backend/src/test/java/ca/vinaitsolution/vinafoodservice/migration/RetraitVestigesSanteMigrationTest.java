package ca.vinaitsolution.vinafoodservice.migration;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VF-78 : changesets qui retirent les vestiges de santé hérités du socle. Chacun est joué par Liquibase, seul, sur la base déjà
 * migrée par le changelog maître (journal Liquibase distinct, propre à chaque essai) : avec des vestiges (base existante), puis
 * sans (base vierge), rejoué, et retour arrière.
 */
class RetraitVestigesSanteMigrationTest extends IntegrationPostgres {

    private static final String NOTIFICATION = "db/changelog/notification/retrait-type-complication.sql";

    @Test
    void doitRetirerLesDestinatairesDuTypeComplicationSansToucherAuxAutresTypes() throws Exception {
        // Arrange
        UUID locataire = inscrire();
        designer(locataire, "{\"COMPLICATION\": [\"a@exemple.ca\"], \"EVENEMENT_SECURITE\": [\"b@exemple.ca\"]}");
        UUID sansComplication = inscrire();
        designer(sansComplication, "{\"REPONSE_FOURNISSEUR\": [\"c@exemple.ca\"]}");

        // Act
        jouer(NOTIFICATION, "test");

        // Assert
        assertThat(parType(locataire)).isEqualTo("{\"EVENEMENT_SECURITE\": [\"b@exemple.ca\"]}");
        assertThat(parType(sansComplication)).isEqualTo("{\"REPONSE_FOURNISSEUR\": [\"c@exemple.ca\"]}");
    }

    @Test
    void doitPasserSansEffetSurUneBaseSansVestigePuisAdmettreLeRetourArriere() throws Exception {
        // Arrange
        UUID locataire = inscrire();
        designer(locataire, "{\"EVENEMENT_SECURITE\": [\"b@exemple.ca\"]}");

        // Act
        jouerAvecRetourArriere(NOTIFICATION, "test");

        // Assert
        assertThat(parType(locataire)).isEqualTo("{\"EVENEMENT_SECURITE\": [\"b@exemple.ca\"]}");
    }

    @Test
    void doitRetirerLesDestinatairesSousLaRlsForceeQuandLeRoleNeLaContournePas() throws Exception {
        // Arrange
        UUID locataire = inscrire();
        designer(locataire, "{\"COMPLICATION\": [\"a@exemple.ca\"]}");
        String bloc = blocDo(NOTIFICATION);

        // Act
        executerSousLeRoleApplicatif(bloc);

        // Assert
        assertThat(parType(locataire)).isEqualTo("{}");
    }

    private static UUID inscrire() {
        UUID locataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO locataire.locataire (locataire_id, code, nom, langues_actives, fuseau_horaire, "
                        + "administrateur_initial) VALUES (:id, :code, 'Tenant VF-78', 'fr-CA', 'America/Toronto', 'essai')")
                .param("id", locataire).param("code", "vf78-" + locataire.toString().substring(0, 8)).update();
        return locataire;
    }

    private static void designer(UUID locataire, String parType) {
        proprietaire().sql("INSERT INTO notification.destinataires (locataire_id, par_type) VALUES (:id, :parType::jsonb)")
                .param("id", locataire).param("parType", parType).update();
    }

    private static String parType(UUID locataire) {
        return proprietaire().sql("SELECT par_type::text FROM notification.destinataires WHERE locataire_id = :id")
                .param("id", locataire).query(String.class).single();
    }

    /** Joue le fichier seul, deux fois (la seconde ne rejoue rien), dans un journal Liquibase neuf. */
    private static void jouer(String fichier, String contextes) throws Exception {
        try (Connection connexion = connexion()) {
            Liquibase liquibase = liquibase(fichier, connexion);
            liquibase.update(new Contexts(contextes), new LabelExpression());
            liquibase.update(new Contexts(contextes), new LabelExpression());
        }
    }

    /** Exécute l'instruction sous le rôle applicatif, soumis à la RLS forcée (ni propriétaire ni superutilisateur). */
    private static void executerSousLeRoleApplicatif(String sql) throws Exception {
        try (Connection connexion = connexion(); Statement instruction = connexion.createStatement()) {
            instruction.execute("SET ROLE " + ROLE_APPLICATION);
            instruction.execute(sql);
            instruction.execute("RESET ROLE");
        }
    }

    /** Joue, retourne en arrière, puis rejoue (Liquibase {@code updateTestingRollback}). */
    private static void jouerAvecRetourArriere(String fichier, String contextes) throws Exception {
        try (Connection connexion = connexion()) {
            liquibase(fichier, connexion).updateTestingRollback(new Contexts(contextes), new LabelExpression());
        }
    }

    private static Liquibase liquibase(String fichier, Connection connexion) throws Exception {
        Database base = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connexion));
        String suffixe = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        base.setDatabaseChangeLogTableName("essai_journal_" + suffixe);
        base.setDatabaseChangeLogLockTableName("essai_verrou_" + suffixe);
        Liquibase liquibase = new Liquibase(fichier, new ClassLoaderResourceAccessor(), base);
        liquibase.setChangeLogParameter("role_application", ROLE_APPLICATION);
        return liquibase;
    }

    private static Connection connexion() throws Exception {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    /** Bloc {@code DO $$ … $$;} du changeset, tel que Liquibase l'exécute. */
    private static String blocDo(String fichier) throws IOException {
        try (InputStream flux = RetraitVestigesSanteMigrationTest.class.getClassLoader().getResourceAsStream(fichier)) {
            String texte = new String(flux.readAllBytes(), StandardCharsets.UTF_8);
            int debut = texte.indexOf("DO $$");
            return texte.substring(debut, texte.indexOf("$$;", debut + "DO $$".length()) + "$$;".length());
        }
    }
}
