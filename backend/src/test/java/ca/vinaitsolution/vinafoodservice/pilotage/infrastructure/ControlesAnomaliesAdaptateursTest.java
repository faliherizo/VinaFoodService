package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ArticlesRecusPublies;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PertesStockPubliees;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ArticlesRecusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BilansMetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PertesStockPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ArticleRecuPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BilanMetsPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteStockPilotageVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.BilansMetsPublies;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sources des contrôles de cohérence de VF-39 sur PostgreSQL réel, du port publié de chaque module à la couche anticorruption du
 * pilotage : bilans des mets (production), pertes supérieures au stock (inventaire), articles reçus (approvisionnement) ; tenant
 * isolé, sites et période respectés.
 */
class ControlesAnomaliesAdaptateursTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);

    @Autowired
    private BilansMetsPilotage bilans;
    @Autowired
    private PertesStockPilotage pertes;
    @Autowired
    private ArticlesRecusPilotage articles;
    @Autowired
    private BilansMetsPublies bilansPublies;
    @Autowired
    private PertesStockPubliees pertesPubliees;
    @Autowired
    private ArticlesRecusPublies articlesPublies;

    private final UUID tenant = UUID.randomUUID();
    private final LocataireId locataire = new LocataireId(tenant);
    private final UUID site = UUID.randomUUID();
    private final UUID diner = UUID.randomUUID();
    private final UUID recette = UUID.randomUUID();

    @Test
    void doitBalancerChaqueMetsProduitAvecSesServiesSurplusEtPertesEnVigueur() {
        // Arrange
        UUID production = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                VALUES (:t, :id, :s, :jour, :repas, :r, 'Sauté de bœuf', 40, 40, 36, 'essai', now()),
                       (:t, gen_random_uuid(), :s, :jour, :repas, gen_random_uuid(), 'Riz', 40, NULL, NULL, 'essai', now()),
                       (:autre, gen_random_uuid(), :s, :jour, :repas, :r, 'Sauté de bœuf', 9, 9, 9, 'essai', now())
                """).param("t", tenant).param("id", production).param("s", site).param("jour", JOUR).param("repas", diner)
                .param("r", recette).param("autre", UUID.randomUUID()).update();
        proprietaire().sql("""
                INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, portions,
                                                utiliser_au_plus_tard, lieu_id, nom_lieu, production_id, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Sauté de bœuf', 5, :jour, gen_random_uuid(), 'Chambre froide', :p,
                        'essai', now())
                """).param("t", tenant).param("s", site).param("jour", JOUR).param("repas", diner).param("r", recette)
                .param("p", production).update();
        UUID corrigee = UUID.randomUUID();
        perte(corrigee, "4", null);
        perte(UUID.randomUUID(), "2", corrigee);

        // Act
        Map<UUID, List<BilanMetsPilotageVue>> lus = bilans.bilans(locataire, new CriteresJoursSites(Set.of(site), JOUR, JOUR));

        // Assert
        assertThat(lus).containsOnlyKeys(site);
        assertThat(lus.get(site)).singleElement().satisfies(bilan -> {
            assertThat(bilan.mets()).isEqualTo(new BilanMetsPilotageVue.Mets(recette, "Sauté de bœuf"));
            assertThat(bilan.produites()).isEqualByComparingTo("40");
            assertThat(bilan.sorties().total()).isEqualByComparingTo("43");
            assertThat(bilan.sorties().perdues()).isEqualByComparingTo("2");
        });
        assertThat(bilansPublies.bilans(locataire, new BilansMetsPublies.Demande(Set.of(), JOUR, JOUR))).isEmpty();
    }

    private void perte(UUID id, String quantite, UUID corrige) {
        proprietaire().sql("""
                INSERT INTO production.perte (locataire_id, id, site_id, jour, type_repas_id, objet_nature, objet_id, objet_nom, quantite,
                                              categorie_id, cause_id, valeur_partielle, depassement_confirme, corrige_id,
                                              motif_correction, saisie_par, saisie_le)
                VALUES (:t, :id, :s, :jour, :repas, 'METS', :r, 'Sauté de bœuf', :quantite::numeric, gen_random_uuid(), gen_random_uuid(),
                        false, false, :corrige, CASE WHEN :corrige::uuid IS NULL THEN NULL ELSE 'Recompté' END, 'essai', now())
                """).param("t", tenant).param("id", id).param("s", site).param("jour", JOUR).param("repas", diner).param("r", recette)
                .param("quantite", quantite).param("corrige", corrige).update();
    }

    @Test
    void doitRendreLesPertesQuiDepassentLeStockJusteAvantElles() {
        // Arrange
        UUID farine = UUID.randomUUID();
        Instant debut = Instant.parse("2026-12-03T08:00:00Z");
        mouvement(farine, "ENTREE", "5", debut);
        UUID excedentaire = mouvement(farine, "PERTE", "-8", debut.plusSeconds(60));
        mouvement(farine, "ENTREE", "10", debut.plusSeconds(120));
        mouvement(farine, "PERTE", "-1", debut.plusSeconds(180));
        mouvement(farine, "PERTE", "-2", debut.minusSeconds(86_400 * 10L));

        // Act
        Map<UUID, List<PerteStockPilotageVue>> lues = pertes.pertes(locataire, new CriteresSaisiesPilotage(Set.of(site),
                debut.minusSeconds(3_600), debut.plusSeconds(3_600)));

        // Assert
        assertThat(lues.get(site)).singleElement().satisfies(perte -> {
            assertThat(perte.mouvementId()).isEqualTo(excedentaire);
            assertThat(perte.perdue()).isEqualByComparingTo("8");
            assertThat(perte.stockAvant()).isEqualByComparingTo("3");
        });
        assertThat(pertesPubliees.pertesSuperieuresAuStock(locataire, new PertesStockPubliees.Demande(Set.of(), debut, debut))).isEmpty();
    }

    private UUID mouvement(UUID denree, String nature, String quantite, Instant le) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                                  motif_id, auteur, survenu_le)
                VALUES (:t, :id, :site, :denree, :nature, :quantite::numeric, gen_random_uuid(), 0, 0, gen_random_uuid(), 'essai', :le)
                """).param("t", tenant).param("id", id).param("site", site).param("denree", denree).param("nature", nature)
                .param("quantite", quantite).param("le", Timestamp.from(le)).update();
        return id;
    }

    @Test
    void doitRendreLesArticlesDesReceptionsAttesteesAvecLeursQuantitesEtPrix() {
        // Arrange
        UUID farine = UUID.randomUUID();
        UUID commande = commande("CF-0042", farine);
        reception(commande, farine, "ATTESTEE", JOUR);
        UUID enCours = commande("CF-0043", farine);
        reception(enCours, farine, "EN_COURS", JOUR);

        // Act
        Map<UUID, List<ArticleRecuPilotageVue>> lus = articles.articles(locataire, new CriteresJoursSites(Set.of(site), JOUR, JOUR));

        // Assert
        assertThat(lus.get(site)).singleElement().satisfies(article -> {
            assertThat(article.commande()).isEqualTo(new ArticleRecuPilotageVue.Commande(commande, "CF-0042", JOUR));
            assertThat(article.nomDenree()).isEqualTo("Farine tout usage");
            assertThat(article.quantites().commandee()).isEqualByComparingTo("3");
            assertThat(article.quantites().livree()).isEqualByComparingTo("5");
            assertThat(article.prix().convenu()).isEqualByComparingTo("20");
            assertThat(article.prix().recu()).hasValueSatisfying(prix -> assertThat(prix).isEqualByComparingTo("23"));
            assertThat(article.prix().estSubstitue()).isTrue();
            assertThat(article.cle()).isEqualTo(commande + "|" + farine);
        });
        assertThat(articlesPublies.articles(locataire, new ArticlesRecusPublies.Demande(Set.of(), JOUR, JOUR))).isEmpty();
        assertThat(articles.articles(locataire, new CriteresJoursSites(Set.of(site), JOUR.plusDays(1), JOUR.plusDays(2)))).isEmpty();
    }

    private UUID commande(String numero, UUID denree) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au,
                                                        livraison_le, etat, version, prepare_par, prepare_le, modifie_par, modifie_le,
                                                        envoyee_le)
                VALUES (:t, :id, :numero, :site, gen_random_uuid(), :jour, :jour, :jour, 'ENVOYEE', 2, 'essai', now(), 'essai', now(), now())
                """).param("t", tenant).param("id", id).param("numero", numero).param("site", site).param("jour", JOUR).update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id,
                                                              code_produit, format, facteur, besoin_menus, stock, en_attente, proposee,
                                                              commandee, prix)
                VALUES (:t, :c, :d, 'Farine tout usage', gen_random_uuid(), gen_random_uuid(), 'F-10', 'Sac de 10 kg', 10, 30, 0, 0, 3, 3,
                        20)
                """).param("t", tenant).param("c", id).param("d", denree).update();
        return id;
    }

    private void reception(UUID commande, UUID denree, String etat, LocalDate livreeLe) {
        UUID reception = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.reception (locataire_id, id, commande_id, bon_livraison, livree_le, etat, version,
                                                         commencee_par, commencee_le, modifie_par, modifie_le)
                VALUES (:t, :id, :c, 'BL-1', :jour, 'EN_COURS', 1, 'essai', now(), 'essai', now())
                """).param("t", tenant).param("id", reception).param("c", commande).param("jour", livreeLe).update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.constat_reception (locataire_id, reception_id, denree_id, rang, quantite_livree,
                                                                 quantite_retournee, substitution, prix_substitution, substitution_acceptee,
                                                                 saisi_par, saisi_le)
                VALUES (:t, :r, :d, 1, 2, 0, NULL, NULL, NULL, 'essai', now()),
                       (:t, :r, :d, 2, 3, 0, 'Farine de blé entier', 23, true, 'essai', now())
                """).param("t", tenant).param("r", reception).param("d", denree).update();
        if ("ATTESTEE".equals(etat)) {
            proprietaire().sql("""
                    UPDATE approvisionnement.reception SET etat = 'ATTESTEE', attestee_par = 'essai', attestee_le = now()
                    WHERE locataire_id = :t AND id = :id
                    """).param("t", tenant).param("id", reception).update();
        }
    }
}
