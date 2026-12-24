package ca.vinaitsolution.vinafoodservice.migration;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VF-85 (ADR 0201) : reprise des appartenances en périodes datées et rattachement explicite au donneur d'ordre. La base partagée des
 * essais est déjà migrée : chaque essai travaille dans une seule transaction, annulée à la fin. Liquibase y voit une connexion dont
 * la validation pose un point de sauvegarde et l'annulation revient au dernier point : ses écritures restent dans la transaction. Les deux changesets y sont marqués joués dans un journal neuf, retournés en arrière (schéma de
 * VF-01c), puis rejoués sur des données de VF-01c.
 */
class AppartenanceDateeMigrationTest extends IntegrationPostgres {

    private static final String FICHIER = "db/changelog/identite/appartenance-datee.sql";
    private static final String REPRISE = "--changeset vinafood:identite:vf85-reprise-donneur-ordre";
    private static final String ROLE_SOUMIS = "essai_proprietaire_vf85";

    private Connection reelle;
    private Savepoint jalon;
    private Liquibase liquibase;
    private final UUID locataire = UUID.randomUUID();
    private final UUID partenaire = UUID.randomUUID();
    private final UUID cheffe = UUID.randomUUID();
    private final UUID gestionnaire = UUID.randomUUID();

    @BeforeEach
    void ouvrirUneTransactionQueLiquibaseNeValidePas() throws Exception {
        reelle = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        reelle.setAutoCommit(false);
        poserUnJalon();
        Connection sansValidation = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class}, (proxy, methode, arguments) -> relayer(methode, arguments));
        Database base = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(sansValidation));
        String suffixe = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        base.setDatabaseChangeLogTableName("essai_journal_" + suffixe);
        base.setDatabaseChangeLogLockTableName("essai_verrou_" + suffixe);
        liquibase = new Liquibase(FICHIER, new ClassLoaderResourceAccessor(), base);
        liquibase.setChangeLogParameter("role_application", ROLE_APPLICATION);
        liquibase.setChangeLogParameter("fuseau_plateforme", "America/Toronto");
        liquibase.changeLogSync(new Contexts(), new LabelExpression());
        executer("INSERT INTO locataire.locataire (locataire_id, code, nom, langues_actives, fuseau_horaire, administrateur_initial) "
                + "VALUES ('" + locataire + "', 'vf85-" + locataire.toString().substring(0, 8) + "', 'Tenant VF-85', 'fr-CA', "
                + "'America/Toronto', 'essai')");
        utilisateur(cheffe, "cheffe", "2025-11-02T10:00:00Z");
        utilisateur(gestionnaire, "gestionnaire", "2025-11-02T23:30:00-05:00");
    }

    @AfterEach
    void annuler() throws SQLException {
        reelle.rollback();
        reelle.close();
    }

    @Test
    void doitRevenirAuSchemaDeVf01cEnNeGardantQueLesAppartenancesPartenairesEnCours() throws Exception {
        // Arrange
        periode(cheffe, partenaire, "2025-12-01");
        periode(gestionnaire, null, "2026-01-05");
        executer("UPDATE identite.appartenance_organisation SET fin = DATE '2026-01-05' WHERE locataire_id = '" + locataire + "'"
                + " AND utilisateur_id = '" + cheffe + "'");
        periode(cheffe, partenaire, "2026-01-05");

        // Act
        liquibase.rollback(2, new Contexts(), new LabelExpression());

        // Assert
        assertThat(colonnes()).containsExactly("locataire_id", "utilisateur_id", "partenaire_id", "modifie_le");
        assertThat(lignes("SELECT utilisateur_id || ' ' || partenaire_id FROM identite.appartenance_organisation "
                + "WHERE locataire_id = '" + locataire + "'")).containsExactly(cheffe + " " + partenaire);
    }

    @Test
    void doitDaterAuJourCivilDeLaPlateformeEtRattacherExplicitementLesAutresUtilisateursAuDonneurDOrdre() throws Exception {
        // Arrange
        liquibase.rollback(2, new Contexts(), new LabelExpression());
        executer("INSERT INTO identite.appartenance_organisation (locataire_id, utilisateur_id, partenaire_id, modifie_le) VALUES ('"
                + locataire + "', '" + cheffe + "', '" + partenaire + "', TIMESTAMPTZ '2026-03-04T23:30:00-05:00')");

        // Act
        liquibase.update(new Contexts(), new LabelExpression());

        // Assert
        assertThat(lignes("SELECT utilisateur_id || ' ' || donneur_ordre || ' ' || coalesce(partenaire_id::text, '-') || ' ' || debut "
                + "|| ' ' || coalesce(fin::text, '-') || ' ' || (id = md5(locataire_id::text || utilisateur_id::text || "
                + "CASE WHEN donneur_ordre THEN 'vf85-donneur-ordre' ELSE 'vf85-appartenance' END)::uuid) "
                + "FROM identite.appartenance_organisation WHERE locataire_id = '" + locataire + "' ORDER BY donneur_ordre"))
                .containsExactly(cheffe + " false " + partenaire + " 2026-03-04 - true",
                        gestionnaire + " true - 2025-11-02 - true");
    }

    @Test
    void doitNeRienAjouterEnRejouantLaRepriseDuDonneurDOrdre() throws Exception {
        // Arrange
        String reprise = repriseDuDonneurDOrdre();
        executer(reprise);
        long avant = compter();

        // Act
        executer(reprise);

        // Assert
        assertThat(compter()).isEqualTo(avant).isEqualTo(2);
    }

    @Test
    void doitRattacherAuDonneurDOrdreSousLaRlsForceeQuandLeRoleNeLaContournePas() throws Exception {
        // Arrange
        periode(cheffe, partenaire, "2026-01-05");
        String reprise = repriseDuDonneurDOrdre();
        executer("CREATE ROLE " + ROLE_SOUMIS + " NOLOGIN NOSUPERUSER NOBYPASSRLS");
        executer("GRANT USAGE ON SCHEMA locataire, identite TO " + ROLE_SOUMIS);
        executer("GRANT SELECT ON locataire.locataire, identite.utilisateur TO " + ROLE_SOUMIS);
        executer("GRANT SELECT, INSERT ON identite.appartenance_organisation TO " + ROLE_SOUMIS);
        executer("SET ROLE " + ROLE_SOUMIS);

        // Act
        executer(reprise);

        // Assert
        executer("RESET ROLE");
        assertThat(lignes("SELECT utilisateur_id || ' ' || donneur_ordre FROM identite.appartenance_organisation "
                + "WHERE locataire_id = '" + locataire + "' ORDER BY donneur_ordre"))
                .containsExactly(cheffe + " false", gestionnaire + " true");
    }

    private Object relayer(Method methode, Object[] arguments) throws Throwable {
        return switch (methode.getName()) {
            case "commit" -> poserUnJalon();
            case "rollback" -> revenirAuJalon(arguments);
            case "setAutoCommit", "close" -> null;
            case "getAutoCommit" -> false;
            default -> invoquer(methode, arguments);
        };
    }

    private Object poserUnJalon() throws SQLException {
        jalon = reelle.setSavepoint();
        return null;
    }

    /** Annulation demandée par Liquibase : jusqu'au dernier jalon, jamais au-delà (les données de l'essai restent). */
    private Object revenirAuJalon(Object[] arguments) throws SQLException {
        reelle.rollback(arguments == null || arguments.length == 0 ? jalon : (Savepoint) arguments[0]);
        return null;
    }

    private Object invoquer(Method methode, Object[] arguments) throws Throwable {
        try {
            return methode.invoke(reelle, arguments);
        } catch (InvocationTargetException exception) {
            throw exception.getCause();
        }
    }

    private void utilisateur(UUID id, String sujet, String creeLe) throws SQLException {
        try (PreparedStatement insertion = reelle.prepareStatement("INSERT INTO identite.utilisateur (locataire_id, id, sujet, "
                + "nom_affiche, est_actif, cree_le) VALUES (?, ?, ?, 'Utilisateur VF-85', true, ?)")) {
            insertion.setObject(1, locataire);
            insertion.setObject(2, id);
            insertion.setString(3, sujet);
            insertion.setObject(4, OffsetDateTime.parse(creeLe));
            insertion.executeUpdate();
        }
        poserUnJalon();
    }

    /** Période en cours au schéma de VF-85 : sans organisation, au donneur d'ordre. */
    private void periode(UUID utilisateur, UUID organisation, String debut) throws SQLException {
        try (PreparedStatement insertion = reelle.prepareStatement("INSERT INTO identite.appartenance_organisation (locataire_id, id, "
                + "utilisateur_id, donneur_ordre, partenaire_id, debut) VALUES (?, ?, ?, ?, ?, ?)")) {
            insertion.setObject(1, locataire);
            insertion.setObject(2, UUID.randomUUID());
            insertion.setObject(3, utilisateur);
            insertion.setBoolean(4, organisation == null);
            insertion.setObject(5, organisation);
            insertion.setObject(6, LocalDate.parse(debut));
            insertion.executeUpdate();
        }
        poserUnJalon();
    }

    private void executer(String sql) throws SQLException {
        try (Statement instruction = reelle.createStatement()) {
            instruction.execute(sql);
        }
        poserUnJalon();
    }

    private List<String> lignes(String sql) throws SQLException {
        List<String> lues = new ArrayList<>();
        try (Statement instruction = reelle.createStatement(); ResultSet resultat = instruction.executeQuery(sql)) {
            while (resultat.next()) {
                lues.add(resultat.getString(1));
            }
        }
        return lues;
    }

    private long compter() throws SQLException {
        return Long.parseLong(lignes("SELECT count(*) FROM identite.appartenance_organisation WHERE locataire_id = '" + locataire + "'")
                .getFirst());
    }

    private List<String> colonnes() throws SQLException {
        return lignes("SELECT column_name FROM information_schema.columns WHERE table_schema = 'identite' "
                + "AND table_name = 'appartenance_organisation' ORDER BY ordinal_position");
    }

    /** Bloc {@code DO $$ … $$;} de la reprise, tel que Liquibase l'exécute. */
    private static String repriseDuDonneurDOrdre() throws IOException {
        try (InputStream flux = AppartenanceDateeMigrationTest.class.getClassLoader().getResourceAsStream(FICHIER)) {
            String texte = new String(flux.readAllBytes(), StandardCharsets.UTF_8);
            int debut = texte.indexOf("\nDO $$", texte.indexOf(REPRISE)) + 1;
            return texte.substring(debut, texte.indexOf("\n$$;", debut) + "\n$$;".length())
                    .replace("${fuseau_plateforme}", "America/Toronto");
        }
    }
}
