package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Index de la liste des fournisseurs facturés (VF-84, ENF-12) : le dernier nom de chaque fournisseur se lit dans l'ordre de
 * {@code facture_fournisseur_saisie_ix}, par un parcours d'index seul, sans tri ; sans lui, toutes les factures du tenant sont
 * triées. Plans pris sous le rôle applicatif et la portée du tenant (RLS forcée), dans une transaction annulée.
 */
class FournisseursFacturesIndexPostgresTest extends IntegrationPostgres {

    /**
     * SQL de {@code ControlePrixLectureAdaptateur.FOURNISSEURS}, tel que le traduit Hibernate (rang par groupe, 200 au plus, tenant
     * lié) ; recopié à la main : à reprendre si cette requête HQL change.
     */
    private static final String FOURNISSEURS = """
            select r.fournisseur_id, r.fournisseur_nom from (
                select f.fournisseur_id as fournisseur_id, f.fournisseur_nom as fournisseur_nom,
                       row_number() over (partition by f.fournisseur_id order by f.saisie_le desc, f.id) as rang
                from finance.facture f where f.locataire_id = ?) r
            where r.rang = 1 order by r.fournisseur_id fetch first 200 rows only""";

    @Test
    void doitLireLesFournisseursFacturesParLIndexSansTrier() throws Exception {
        // Arrange
        UUID locataire = volumeDeFactures(UUID.fromString("0c7e5f1a-2b3d-4e8f-9a6b-1d2c3e4f5a01"));

        // Act
        String plan = String.join("\n", plan(locataire, false));

        // Assert
        assertThat(plan).contains("Index Only Scan using facture_fournisseur_saisie_ix").doesNotContain("Sort").doesNotContain("Seq Scan");
    }

    @Test
    void doitTrierToutesLesFacturesSansLIndex() throws Exception {
        // Arrange
        UUID locataire = volumeDeFactures(UUID.fromString("0c7e5f1a-2b3d-4e8f-9a6b-1d2c3e4f5a02"));

        // Act
        String plan = String.join("\n", plan(locataire, true));

        // Assert
        assertThat(plan).contains("Sort Key: f.fournisseur_id, f.saisie_le DESC, f.id").doesNotContain("facture_fournisseur_saisie_ix");
    }

    /** 5 000 factures de 50 fournisseurs dans un tenant ; carte de visibilité et statistiques à jour. */
    private static UUID volumeDeFactures(UUID locataire) {
        proprietaire().sql("""
                INSERT INTO finance.facture (locataire_id, id, numero, date_facture, fournisseur_id, fournisseur_nom, site_id,
                    commande_id, commande_numero, devise, saisie_par, saisie_le, devise_tenue, taux, taux_date_effet)
                SELECT :t, gen_random_uuid(), 'F-' || rang, date '2026-01-01' + (rang % 300),
                    ('00000000-0000-0000-0000-' || lpad(((rang % 50) + 1)::text, 12, '0'))::uuid, 'Fournisseur ' || (rang % 50),
                    gen_random_uuid(), gen_random_uuid(), 'C-' || rang, 'CAD', 'essai',
                    timestamptz '2026-01-01' + (rang || ' minutes')::interval, 'CAD', 1, date '2026-01-01'
                FROM generate_series(1, 5000) rang""").param("t", locataire).update();
        proprietaire().sql("VACUUM ANALYZE finance.facture").update();
        return locataire;
    }

    private static List<String> plan(UUID locataire, boolean sansIndex) throws Exception {
        try (Connection connexion = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement instruction = connexion.createStatement()) {
            connexion.setAutoCommit(false);
            if (sansIndex) {
                instruction.execute("DROP INDEX finance.facture_fournisseur_saisie_ix");
            }
            instruction.execute("SET LOCAL ROLE " + ROLE_APPLICATION);
            try (PreparedStatement portee = connexion.prepareStatement("SELECT set_config('app.locataire_id', ?, true)")) {
                portee.setString(1, locataire.toString());
                portee.executeQuery().close();
            }
            List<String> lignes = new ArrayList<>();
            try (PreparedStatement requete = connexion.prepareStatement("EXPLAIN (ANALYZE, COSTS OFF, TIMING OFF, SUMMARY OFF) "
                    + FOURNISSEURS)) {
                requete.setObject(1, locataire);
                try (ResultSet resultat = requete.executeQuery()) {
                    while (resultat.next()) {
                        lignes.add(resultat.getString(1));
                    }
                }
            }
            connexion.rollback();
            return lignes;
        }
    }
}
