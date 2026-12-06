package ca.vinaitsolution.vinafoodservice.isolation;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** MT-CA-6 et MT-CA-8 : isolation vérifiée dans le catalogue PostgreSQL, pas seulement dans le code. */
class InspectionCatalogueTest extends IntegrationPostgres {

    private static final String SCHEMAS = "('locataire', 'organisation', 'referentiel', 'patient', 'audit', 'pharmacie', "
            + "'microbiologie', 'consommation', 'decision', 'intervention', 'suivi', 'catalogue', 'prevision', 'tarification', 'recette', "
            + "'approvisionnement', 'pilotage')";

    @Test
    void doitForcerLaRlsSurChaqueTableMetier() {
        // Act
        List<Map<String, Object>> tables = proprietaire().sql("SELECT c.relname, c.relrowsecurity, c.relforcerowsecurity, "
                + "(SELECT count(*) FROM pg_policy p WHERE p.polrelid = c.oid AND p.polname = 'isolation_locataire') "
                + "AS politiques FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                + "WHERE c.relkind = 'r' AND n.nspname IN " + SCHEMAS).query().listOfRows();

        // Assert
        assertThat(tables).isNotEmpty().allSatisfy(table -> assertThat(table)
                .containsEntry("relrowsecurity", true).containsEntry("relforcerowsecurity", true)
                .containsEntry("politiques", 1L));
    }

    @Test
    void doitPorterLeTenantObligatoireEnTeteDeChaqueClePrimaire() {
        // Act
        List<String> fautives = proprietaire().sql("SELECT c.relname FROM pg_class c "
                + "JOIN pg_namespace n ON n.oid = c.relnamespace JOIN pg_constraint k ON k.conrelid = c.oid "
                + "AND k.contype = 'p' JOIN pg_attribute a ON a.attrelid = c.oid AND a.attnum = k.conkey[1] "
                + "WHERE c.relkind = 'r' AND n.nspname IN " + SCHEMAS
                + " AND NOT (a.attname = 'locataire_id' AND a.attnotnull)").query(String.class).list();

        // Assert
        assertThat(fautives).isEmpty();
    }

    @Test
    void doitConnecterLApplicationAvecUnRoleQuiNeContournePasLaRls() {
        // Act
        Map<String, Object> role = proprietaire().sql("SELECT rolsuper, rolbypassrls, "
                + "(SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                + "WHERE pg_get_userbyid(c.relowner) = :role AND n.nspname IN " + SCHEMAS + ") AS tables_possedees "
                + "FROM pg_roles WHERE rolname = :role").param("role", ROLE_APPLICATION).query().singleRow();

        // Assert
        assertThat(role).containsEntry("rolsuper", false).containsEntry("rolbypassrls", false)
                .containsEntry("tables_possedees", 0L);
    }

    @Test
    void doitReserverLaPorteePlateformeAuRegistreDesTenantsEtAuSchemaPlateforme() {
        // Act
        List<String> tables = proprietaire().sql("SELECT n.nspname || '.' || c.relname FROM pg_policy p "
                + "JOIN pg_class c ON c.oid = p.polrelid JOIN pg_namespace n ON n.oid = c.relnamespace "
                + "WHERE pg_get_expr(p.polqual, p.polrelid) LIKE '%app.portee%'").query(String.class).list();

        // Assert
        assertThat(tables).contains("locataire.locataire", "plateforme.offre")
                .allMatch(table -> table.equals("locataire.locataire") || table.startsWith("plateforme."));
    }

    @Test
    void doitForcerLaRlsSurChaqueTableDeLEditeurEtNeJamaisYPorterDeDonneeDeTenant() {
        // Act
        List<Map<String, Object>> tables = proprietaire().sql("SELECT c.relname, c.relrowsecurity, c.relforcerowsecurity, "
                + "(SELECT count(*) FROM pg_policy p WHERE p.polrelid = c.oid AND p.polname = 'isolation_plateforme') AS politiques, "
                + "(SELECT count(*) FROM pg_attribute a WHERE a.attrelid = c.oid AND a.attname = 'locataire_id' AND NOT a.attisdropped) "
                + "AS colonnes_tenant FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                + "WHERE c.relkind = 'r' AND n.nspname = 'plateforme'").query().listOfRows();

        // Assert
        assertThat(tables).isNotEmpty().allSatisfy(table -> assertThat(table)
                .containsEntry("relrowsecurity", true).containsEntry("relforcerowsecurity", true)
                .containsEntry("politiques", 1L).containsEntry("colonnes_tenant", 0L));
    }

    @Test
    void doitInterdireLaModificationDuJournalDeConsultationAuRoleApplicatif() {
        // Act
        List<String> droits = proprietaire().sql("SELECT privilege_type FROM information_schema.role_table_grants "
                + "WHERE grantee = :role AND table_schema = 'audit' AND table_name = 'consultation_sensible'")
                .param("role", ROLE_APPLICATION).query(String.class).list();

        // Assert
        assertThat(droits).containsExactlyInAnyOrder("SELECT", "INSERT");
    }
}
