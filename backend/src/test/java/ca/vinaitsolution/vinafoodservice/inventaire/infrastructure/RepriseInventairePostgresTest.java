package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CibleRepriseContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.RepriseFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LieuxInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PeriodesCloses;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SitesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ValorisationInventairePubliee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.CalendrierOuverture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.adaptateur.RepriseInventaireAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Reprise de l'inventaire d'ouverture sur PostgreSQL réel (VF-49, EF-59) : suite de contrat de la cible contre l'assemblage réel
 * (sites, lieux et unités du tenant, denrées du catalogue par code, journal et lots sous RLS), dans une transaction par appel
 * comme celle d'un lot ; entrée {@code REPRISE} écrite au coût repris avec son lot ; site déjà exploité refusé.
 */
class RepriseInventairePostgresTest extends IntegrationPostgres implements CibleRepriseContrat {

    private final UUID locataire = UUID.randomUUID();
    private final UUID camp = UUID.randomUUID();
    private final UUID cafeteria = UUID.randomUUID();
    private final UUID chambre = UUID.randomUUID();
    private final UUID kg = UUID.randomUUID();
    private final UUID caisse = UUID.randomUUID();
    private final UUID farine = UUID.randomUUID();

    @Autowired
    private SitesInventaire sites;
    @Autowired
    private LieuxInventaire lieux;
    @Autowired
    private ReferencesInventaire references;
    @Autowired
    private DenreesInventaire denrees;
    @Autowired
    private MouvementRepository mouvements;
    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
    @Autowired
    private Horloge horloge;
    @Autowired
    private PeriodesCloses periodes;
    @Autowired
    private ValorisationInventairePubliee valorisation;
    @Autowired
    private PlatformTransactionManager transactions;
    private CibleReprise cible;

    @BeforeEach
    void preparerLeTenant() {
        site(camp, "CAMP");
        site(cafeteria, "CAF");
        proprietaire().sql("INSERT INTO organisation.lieu_stockage (locataire_id, id, installation_id, code, nom) VALUES (:t, :id, :s, 'CF-1', "
                + "'Chambre froide')").param("t", locataire).param("id", chambre).param("s", camp).update();
        unites();
        proprietaire().sql("INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, modifie_par) "
                + "VALUES (:t, :id, 'EPI-3', 'Farine tout usage', :t, :u, 'essai')").param("t", locataire).param("id", farine)
                .param("u", kg).update();
        proprietaire().sql("INSERT INTO catalogue.conversion_unite (locataire_id, denree_id, unite_id, facteur) VALUES (:t, :d, :u, 10)")
                .param("t", locataire).param("d", farine).param("u", caisse).update();
        RepriseInventaireAdaptateur reelle = new RepriseInventaireAdaptateur(new ControleOuverture.Sources(
                new ContexteInventaire(permission -> Optional.empty(), sites), lieux, references, denrees), mouvements, entrees,
                new CalendrierOuverture(periodes, horloge));
        cible = new EnTransaction(reelle, new TransactionTemplate(transactions));
    }

    @Override
    public CibleReprise cible() {
        return cible;
    }

    @Override
    public LocataireId locataire() {
        return new LocataireId(locataire);
    }

    @Override
    public List<LigneRepriseVue> lignesValides() {
        return List.of(ligne(2, "CAMP", "epi-3", "10", "KG", "1,80", "", ""),
                ligne(3, "camp", "EPI-3", "2", "caisse", "15", "cf-1", "L-77"));
    }

    @Test
    void doitEcrireLEntreeRepriseAuCoutRepriseEtCreerSonLotAuLieuIndique() {
        // Act
        cible.appliquer(locataire(), lignesValides(), OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR);

        // Assert
        assertThat(proprietaire().sql("SELECT nature, origine_type, quantite, cout_unitaire, auteur FROM inventaire.mouvement "
                + "WHERE locataire_id = :t ORDER BY quantite").param("t", locataire).query().listOfRows()).satisfiesExactly(
                premier -> {
                    assertThat(premier).containsEntry("nature", "ENTREE").containsEntry("origine_type", "REPRISE")
                            .containsEntry("auteur", RepriseFabrique.AUTEUR.sujet());
                    assertThat((BigDecimal) premier.get("cout_unitaire")).isEqualByComparingTo("1.80");
                },
                second -> {
                    assertThat((BigDecimal) second.get("quantite")).isEqualByComparingTo("20");
                    assertThat((BigDecimal) second.get("cout_unitaire")).isEqualByComparingTo("1.5");
                });
        assertThat(proprietaire().sql("SELECT numero, lieu_id FROM inventaire.lot WHERE locataire_id = :t").param("t", locataire)
                .query().listOfRows()).singleElement().satisfies(lot -> assertThat(lot).containsEntry("numero", "L-77")
                .containsEntry("lieu_id", chambre));
    }

    @Test
    void doitRefuserLOuvertureDUnSiteDejaExploite() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                                  auteur, survenu_le)
                VALUES (:t, :id, :s, :d, 'ENTREE', 1, :u, 2, 2, 'essai', now())
                """).param("t", locataire).param("id", UUID.randomUUID()).param("s", cafeteria).param("d", farine).param("u", kg).update();

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire(), List.of(ligne(2, "CAF", "EPI-3", "1", "KG", "2", "", "")),
                OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).singleElement().satisfies(verdict -> assertThat(verdict.erreurs()).singleElement()
                .satisfies(erreur -> assertThat(erreur.code()).isEqualTo("inventaire.reprise.site-en-exploitation")));
    }

    @Test
    void doitPorterLaValeurDeLInventaireDepuisLeJourDOuvertureSaisi() {
        // Arrange
        LocalDate jour = horloge.aujourdhui().minusDays(2);
        Instant debut = jour.atStartOfDay(ZoneId.of("America/Toronto")).toInstant();

        // Act
        cible.appliquer(locataire(), lignesValides(), new OptionsRepriseVue(false, Optional.of(jour)), RepriseFabrique.AUTEUR);

        // Assert
        assertThat(valorisation.valeurs(locataire(), Set.of(camp), debut).getOrDefault(camp, BigDecimal.ZERO)).isEqualByComparingTo("0");
        assertThat(valorisation.valeurs(locataire(), Set.of(camp), debut.plusMillis(1)).get(camp)).isEqualByComparingTo("48");
        assertThat(mouvements.premierMouvement(locataire(), new SiteId(camp))).contains(debut);
    }

    @Test
    void doitRefuserUneOuvertureDansUnePeriodeQueLeTenantTientPourClose() {
        // Arrange
        OptionsRepriseVue close = new OptionsRepriseVue(false, Optional.of(horloge.aujourdhui().minusDays(70)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> cible.valider(locataire(), lignesValides(), close))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(ErreurChamp::code)
                        .containsExactly("inventaire.reprise.date-ouverture.periode-close"));
    }

    @Test
    void doitIgnorerLesSitesEtLesDenreesDUnAutreTenant() {
        // Arrange
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(autre, lignesValides(), OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).allSatisfy(verdict -> assertThat(verdict.statut()).isEqualTo(VerdictRepriseVue.Statut.REJETEE));
        assertThat(verdicts.getFirst().erreurs()).extracting(erreur -> erreur.colonne().orElseThrow()).contains("site", "denree", "unite");
    }

    private void site(UUID id, String code) {
        proprietaire().sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du, fuseau) VALUES (:t, :id, :code, "
                + ":code, DATE '2020-01-01', 'America/Toronto')").param("t", locataire).param("id", id).param("code", code).update();
    }

    private void unites() {
        UUID catalogue = UUID.randomUUID();
        proprietaire().sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :c, 'UNITES', "
                + "CAST('{\"fr-CA\": \"Unités\"}' AS jsonb))").param("t", locataire).param("c", catalogue).update();
        Map.of(kg, "KG", caisse, "CAISSE").forEach((id, code) -> proprietaire().sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, "
                        + "id, catalogue_id, code, libelles, ordre, effet_du) VALUES (:t, :id, :c, :code, CAST('{\"fr-CA\": \"unité\"}' AS jsonb), "
                        + "1, DATE '2000-01-01')").param("t", locataire).param("id", id).param("c", catalogue).param("code", code).update());
        proprietaire().sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (:t, 'catalogue.unites', :c)")
                .param("t", locataire).param("c", catalogue).update();
    }

    /** Valeurs dans l'ordre du gabarit, sans péremption : site, denree, quantite, unite, cout_unitaire, lieu, numero_lot. */
    private static LigneRepriseVue ligne(int numero, String... valeurs) {
        return new LigneRepriseVue(numero, Map.of("site", valeurs[0], "denree", valeurs[1], "quantite", valeurs[2], "unite", valeurs[3],
                "cout_unitaire", valeurs[4], "lieu", valeurs[5], "numero_lot", valeurs[6], "peremption", ""));
    }

    /** La cible dans une transaction par appel, comme dans l'unité de travail d'un lot (VF-29). */
    private record EnTransaction(CibleReprise cible, TransactionTemplate transaction) implements CibleReprise {

        @Override
        public GabaritRepriseVue gabarit() {
            return cible.gabarit();
        }

        @Override
        public List<VerdictRepriseVue> valider(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options) {
            return transaction.execute(etat -> cible.valider(locataire, lignes, options));
        }

        @Override
        public List<VerdictRepriseVue> appliquer(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options, Acteur auteur) {
            return transaction.execute(etat -> cible.appliquer(locataire, lignes, options, auteur));
        }
    }
}
