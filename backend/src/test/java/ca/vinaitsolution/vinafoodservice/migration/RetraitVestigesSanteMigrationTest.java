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
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VF-78 : changesets qui retirent les vestiges de santé hérités du socle. Chacun est joué par Liquibase, seul, sur la base déjà
 * migrée par le changelog maître (journal Liquibase distinct, propre à chaque essai) : avec des vestiges (base existante), puis
 * sans (base vierge), rejoué, hors de son contexte, et retour arrière. Les changesets du contexte {@code volume} ne visent que les
 * trois tenants de mesure ; leurs lignes sont retirées après chaque essai.
 */
class RetraitVestigesSanteMigrationTest extends IntegrationPostgres {

    private static final String NOTIFICATION = "db/changelog/notification/retrait-type-complication.sql";
    private static final String IDENTITE = "db/changelog/identite/volume-vf78-retrait-role-depistage.sql";
    private static final String REFERENTIEL = "db/changelog/referentiel/volume-vf78-catalogue-articles.sql";
    /** Tenant de mesure principal du jeu « volume » ; les changesets de ce contexte visent les tenants …01f0 à …01f2. */
    private static final String VOLUME = "0f3c2b1a-0000-4000-8000-0000000001f0";
    private static final String TENANTS_VOLUME = "0f3c2b1a-0000-4000-8000-0000000001f%";
    private static final List<String> TABLES_VOLUME = List.of("referentiel.correspondance_code", "referentiel.designation_catalogue",
            "referentiel.valeur_catalogue", "referentiel.catalogue", "identite.attribution", "identite.permission_role",
            "identite.role", "identite.utilisateur");

    @AfterEach
    void retirerLeJeuVolumeDeLEssai() {
        TABLES_VOLUME.forEach(table -> proprietaire().sql("DELETE FROM " + table + " WHERE locataire_id::text LIKE :tenants")
                .param("tenants", TENANTS_VOLUME).update());
    }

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

    @Test
    void doitRetirerLeRoleVideDuDepistageEtGarderLesAutresRolesDeLApprobatrice() throws Exception {
        // Arrange
        role("role-approbation-depistage", "approbation-depistage", "Approbation du dépistage (fictif)");
        role("role-validation-menus", "validation-menus", "Validation des menus (fictif)");
        proprietaire().sql("INSERT INTO identite.permission_role (locataire_id, role_id, permission) VALUES (:t::uuid, "
                + "md5(:t || 'role-validation-menus')::uuid, 'menu.valider')").param("t", VOLUME).update();
        proprietaire().sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (:t::uuid, "
                + "md5(:t || 'perf-approbateur')::uuid, 'perf-approbateur', 'Approbatrice de mesure', true)").param("t", VOLUME).update();
        attribuer("attribution-approbation-depistage", "role-approbation-depistage");
        attribuer("attribution-validation-menus", "role-validation-menus");

        // Act
        jouer(IDENTITE, "volume");

        // Assert
        assertThat(codesDesRoles()).containsExactly("validation-menus");
        assertThat(compter("identite.attribution")).isEqualTo(1);
        assertThat(compter("identite.permission_role")).isEqualTo(1);
    }

    @Test
    void doitGarderLeRoleHorsDuContexteVolume() throws Exception {
        // Arrange
        role("role-approbation-depistage", "approbation-depistage", "Approbation du dépistage (fictif)");

        // Act
        jouer(IDENTITE, "test");

        // Assert
        assertThat(codesDesRoles()).containsExactly("approbation-depistage");
    }

    @Test
    void doitNeCreerAucunCatalogueHorsDuContexteVolume() throws Exception {
        // Act
        jouer(REFERENTIEL, "test");

        // Assert
        assertThat(compter("referentiel.catalogue")).isZero();
    }

    @Test
    void doitRemplacerLeCataloguePathogeneParUnCatalogueDArticlesDeMemeTaille() throws Exception {
        // Arrange
        catalogue("pathogene", "{\"fr-CA\": \"Pathogènes\"}");
        catalogue("type-installation", "{\"fr-CA\": \"Types d'installation\"}");
        proprietaire().sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                + "SELECT :t::uuid, md5(:t || 'V' || n)::uuid, md5(:t || 'K' || 'pathogene')::uuid, 'P' || n, "
                + "jsonb_build_object('fr-CA', 'Pathogène ' || n), n, DATE '2020-01-01' FROM generate_series(1, 3) AS n")
                .param("t", VOLUME).update();
        proprietaire().sql("INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, "
                + "valeur_catalogue_id, effet_du) SELECT :t::uuid, md5(:t || 'C' || n)::uuid, md5(:t || 'K' || 'pathogene')::uuid, "
                + "'SIL-P', 'SRC-' || n, md5(:t || 'V' || n)::uuid, DATE '2020-01-01' FROM generate_series(1, 2) AS n")
                .param("t", VOLUME).update();

        // Act
        jouer(REFERENTIEL, "volume");

        // Assert
        assertThat(proprietaire().sql("SELECT code FROM referentiel.catalogue WHERE locataire_id = :t::uuid ORDER BY code")
                .param("t", VOLUME).query(String.class).list()).containsExactly("article-fournisseur", "type-installation");
        assertThat(proprietaire().sql("SELECT count(*) FROM referentiel.valeur_catalogue WHERE locataire_id = :t::uuid "
                + "AND catalogue_id = md5(:t || 'K' || 'article-fournisseur')::uuid AND libelles->>'fr-CA' LIKE 'Article %'")
                .param("t", VOLUME).query(Long.class).single()).isEqualTo(300);
        assertThat(proprietaire().sql("SELECT count(*) FROM referentiel.correspondance_code WHERE locataire_id = :t::uuid "
                + "AND systeme_source = 'FOURN-P'").param("t", VOLUME).query(Long.class).single()).isEqualTo(5000);
        assertThat(proprietaire().sql("SELECT count(*) FROM referentiel.correspondance_code WHERE locataire_id::text LIKE :tenants "
                + "AND systeme_source = 'SIL-P'").param("tenants", TENANTS_VOLUME).query(Long.class).single()).isZero();
    }

    @Test
    void doitCreerLeCatalogueDArticlesSurUneBaseSansPathogenePuisLeRetirerAuRetourArriere() throws Exception {
        // Act
        long creees = jouerPuisRetournerEnArriere(REFERENTIEL, "volume", "referentiel.correspondance_code");

        // Assert
        assertThat(creees).isEqualTo(3 * 5000);
        assertThat(compter("referentiel.correspondance_code")).isZero();
        assertThat(compter("referentiel.valeur_catalogue")).isZero();
        assertThat(compter("referentiel.catalogue")).isZero();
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

    private static void role(String graine, String code, String nom) {
        proprietaire().sql("INSERT INTO identite.role (locataire_id, id, code, nom) VALUES (:t::uuid, md5(:t || :g)::uuid, :code, :nom)")
                .param("t", VOLUME).param("g", graine).param("code", code).param("nom", nom).update();
    }

    private static void attribuer(String graine, String role) {
        proprietaire().sql("INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id) VALUES (:t::uuid, "
                        + "md5(:t || :g)::uuid, md5(:t || 'perf-approbateur')::uuid, md5(:t || :r)::uuid)")
                .param("t", VOLUME).param("g", graine).param("r", role).update();
    }

    private static void catalogue(String code, String libelles) {
        proprietaire().sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t::uuid, "
                + "md5(:t || 'K' || :code)::uuid, :code, :libelles::jsonb)").param("t", VOLUME).param("code", code)
                .param("libelles", libelles).update();
    }

    private static List<String> codesDesRoles() {
        return proprietaire().sql("SELECT code FROM identite.role WHERE locataire_id::text LIKE :tenants ORDER BY code")
                .param("tenants", TENANTS_VOLUME).query(String.class).list();
    }

    private static long compter(String table) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id::text LIKE :tenants")
                .param("tenants", TENANTS_VOLUME).query(Long.class).single();
    }

    /** Joue le fichier seul, deux fois (la seconde ne rejoue rien), dans un journal Liquibase neuf. */
    private static void jouer(String fichier, String contextes) throws Exception {
        try (Connection connexion = connexion()) {
            Liquibase liquibase = liquibase(fichier, connexion);
            liquibase.update(new Contexts(contextes), new LabelExpression());
            liquibase.update(new Contexts(contextes), new LabelExpression());
        }
    }

    /** Joue le fichier, compte les lignes créées dans la table, puis retourne en arrière d'un changeset. */
    private static long jouerPuisRetournerEnArriere(String fichier, String contextes, String table) throws Exception {
        try (Connection connexion = connexion()) {
            Liquibase liquibase = liquibase(fichier, connexion);
            liquibase.update(new Contexts(contextes), new LabelExpression());
            long creees = compter(table);
            liquibase.rollback(1, new Contexts(contextes), new LabelExpression());
            return creees;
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
