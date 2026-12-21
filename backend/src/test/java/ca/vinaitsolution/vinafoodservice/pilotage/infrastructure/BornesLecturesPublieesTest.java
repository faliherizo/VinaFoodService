package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ArticlesRecusPublies;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PertesStockPubliees;
import ca.vinaitsolution.vinafoodservice.production.application.port.BilansMetsPublies;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Bornes des lectures publiées aux contrôles de cohérence (VF-39, ADR 0167), sur PostgreSQL réel : une ligne de plus que la borne est
 * refusée explicitement, jamais tronquée — une anomalie tue par troncature serait invisible.
 */
class BornesLecturesPublieesTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);
    private static final Instant MIDI = Instant.parse("2026-12-03T12:00:00Z");
    /** Tables chargées, chacune avant celles qu'elle référence. */
    private static final List<String> TABLES = List.of("production.production", "inventaire.mouvement",
            "approvisionnement.constat_reception", "approvisionnement.reception", "approvisionnement.ligne_commande",
            "approvisionnement.commande");

    @Autowired
    private BilansMetsPublies bilans;
    @Autowired
    private PertesStockPubliees pertes;
    @Autowired
    private ArticlesRecusPublies articles;

    private final UUID tenant = UUID.randomUUID();
    private final LocataireId locataire = new LocataireId(tenant);
    private final UUID site = UUID.randomUUID();

    /** Ces volumes n'ont pas à ralentir les essais suivants, qui partagent la base. */
    @AfterEach
    void retirerLeVolume() {
        TABLES.forEach(table -> proprietaire().sql("DELETE FROM " + table + " WHERE locataire_id = :t").param("t", tenant).update());
        actualiserLesStatistiques();
    }

    /** Chargées d'un coup, les tables ont des statistiques périmées : le plan retenu serait quadratique. */
    private static void actualiserLesStatistiques() {
        proprietaire().sql("ANALYZE " + String.join(", ", TABLES)).update();
    }

    @Test
    void doitRefuserUnBilanDeMetsDePlusQueLaBorne() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                SELECT :t, gen_random_uuid(), :s, :jour, :s, gen_random_uuid(), 'Riz', 40, 40, 36, 'essai', now()
                FROM generate_series(1, :nombre)
                """).param("t", tenant).param("s", site).param("jour", JOUR).param("nombre", BilansMetsPublies.LIGNES_MAX + 1).update();
        actualiserLesStatistiques();
        BilansMetsPublies.Demande demande = new BilansMetsPublies.Demande(Set.of(site), JOUR, JOUR);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> bilans.bilans(locataire, demande))
                .withMessage("au plus 200000 bilans de mets par lecture");
    }

    @Test
    void doitRefuserUnePerteDePlusQueLaBorne() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                                  motif_id, auteur, survenu_le)
                SELECT :t, gen_random_uuid(), :s, gen_random_uuid(), 'PERTE', -1, gen_random_uuid(), 0, 0, gen_random_uuid(), 'essai', :le
                FROM generate_series(1, :nombre)
                """).param("t", tenant).param("s", site).param("le", Timestamp.from(MIDI))
                .param("nombre", PertesStockPubliees.PERTES_MAX + 1).update();
        actualiserLesStatistiques();
        PertesStockPubliees.Demande demande = new PertesStockPubliees.Demande(Set.of(site), MIDI, MIDI.plusSeconds(1));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> pertes.pertesSuperieuresAuStock(locataire, demande))
                .withMessage("au plus 20000 pertes par lecture");
    }

    @Test
    void doitRefuserUnArticleRecuDePlusQueLaBorne() {
        // Arrange
        recevoir(ArticlesRecusPublies.ARTICLES_MAX + 1);
        actualiserLesStatistiques();
        ArticlesRecusPublies.Demande demande = new ArticlesRecusPublies.Demande(Set.of(site), JOUR, JOUR);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> articles.articles(locataire, demande))
                .withMessage("au plus 60000 articles reçus par lecture");
    }

    /** Une commande envoyée de ce nombre d'articles, reçue puis attestée. */
    private void recevoir(int nombre) {
        UUID commande = UUID.randomUUID();
        UUID reception = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au,
                                                        livraison_le, etat, version, prepare_par, prepare_le, modifie_par, modifie_le,
                                                        envoyee_le)
                VALUES (:t, :c, 'CF-0068', :s, gen_random_uuid(), :jour, :jour, :jour, 'ENVOYEE', 2, 'essai', now(), 'essai', now(), now())
                """).param("t", tenant).param("c", commande).param("s", site).param("jour", JOUR).update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id,
                                                              code_produit, format, facteur, besoin_menus, stock, en_attente, proposee,
                                                              commandee, prix)
                SELECT :t, :c, gen_random_uuid(), 'Farine', gen_random_uuid(), gen_random_uuid(), 'F-10', 'Sac de 10 kg', 10, 30, 0, 0, 3,
                       3, 20
                FROM generate_series(1, :nombre)
                """).param("t", tenant).param("c", commande).param("nombre", nombre).update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.reception (locataire_id, id, commande_id, bon_livraison, livree_le, etat, version,
                                                         commencee_par, commencee_le, modifie_par, modifie_le)
                VALUES (:t, :r, :c, 'BL-1', :jour, 'EN_COURS', 1, 'essai', now(), 'essai', now())
                """).param("t", tenant).param("r", reception).param("c", commande).param("jour", JOUR).update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.constat_reception (locataire_id, reception_id, denree_id, rang, quantite_livree,
                                                                 quantite_retournee, saisi_par, saisi_le)
                SELECT locataire_id, :r, denree_id, 1, 3, 0, 'essai', now()
                FROM approvisionnement.ligne_commande WHERE locataire_id = :t AND commande_id = :c
                """).param("t", tenant).param("r", reception).param("c", commande).update();
        proprietaire().sql("""
                UPDATE approvisionnement.reception SET etat = 'ATTESTEE', attestee_par = 'essai', attestee_le = now()
                WHERE locataire_id = :t AND id = :r
                """).param("t", tenant).param("r", reception).update();
    }
}
