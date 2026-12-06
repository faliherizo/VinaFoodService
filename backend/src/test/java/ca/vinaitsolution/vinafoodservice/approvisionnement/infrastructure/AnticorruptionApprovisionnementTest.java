package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.FournisseursApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.MenusApprouves;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.OffresFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.QuantitesEnAttente;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.RecettesServies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SitesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StocksDisponibles;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.FournisseurVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.PresencesPrevuesVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CompositionRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MenuDuJour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ApprovisionnementJeuEssai;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MenusPublies;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ports anticorruption de l'approvisionnement sur PostgreSQL réel (VF-09) : menus approuvés (module menu), présences prévues
 * (prévision), compositions (recette), denrées (catalogue), offres et fournisseurs (tarification, organisation), sites, stock
 * (zéro tant que l'inventaire n'existe pas) et quantités en attente.
 */
class AnticorruptionApprovisionnementTest extends IntegrationPostgres {

    @Autowired
    private MenusApprouves menus;

    @Autowired
    private PresencesPrevues presences;

    @Autowired
    private RecettesServies recettes;

    @Autowired
    private DenreesApprovisionnement denrees;

    @Autowired
    private OffresFournisseur offres;

    @Autowired
    private FournisseursApprovisionnement fournisseurs;

    @Autowired
    private SitesApprovisionnement sites;

    @Autowired
    private StocksDisponibles stocks;

    @Autowired
    private QuantitesEnAttente enAttente;

    @Autowired
    private MenusPublies menusPublies;

    @Autowired
    private PrevisionsPubliees previsionsPubliees;

    private ApprovisionnementJeuEssai jeu;
    private LocataireId locataire;
    private SiteId site;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire());
        site = new SiteId(jeu.cout.site);
    }

    @Test
    void doitRendreLesMenusApprouvesDeChaqueJour() {
        // Act
        List<MenuDuJour> approuves = menus.menus(locataire, site, new PeriodeBesoins(jeu.debut.minusDays(1), jeu.debut.plusDays(1)));

        // Assert
        assertThat(approuves).extracting(MenuDuJour::jour).containsExactly(jeu.debut, jeu.debut.plusDays(1));
        assertThat(approuves.get(0).repas()).singleElement().satisfies(repas -> {
            assertThat(repas.type()).isEqualTo(new TypeRepasId(jeu.diner));
            assertThat(repas.recettes()).containsExactly(new RecetteId(jeu.cout.saute), new RecetteId(jeu.cout.pouletCreme));
        });
    }

    @Test
    void doitTaireLesMenusDUnSiteIllisibleOuDUnePeriodeInversee() {
        // Act
        List<?> illisible = menusPublies.menusApprouves(locataire, "pas-un-site", jeu.debut, jeu.debut);

        // Assert
        assertThat(illisible).isEmpty();
        assertThat(menusPublies.menusApprouves(locataire, null, jeu.debut, jeu.debut)).isEmpty();
        assertThat(menusPublies.menusApprouves(locataire, jeu.cout.site.toString(), jeu.debut, jeu.debut.minusDays(1))).isEmpty();
    }

    @Test
    void doitRendreLesPresencesPrevuesParRepas() {
        // Act
        PresencesPrevuesVue prevues = presences.prevues(locataire, site, new PeriodeBesoins(jeu.debut, jeu.debut.plusDays(1)));

        // Assert
        assertThat(prevues.estDesigne()).isTrue();
        assertThat(prevues.strategie()).isNotBlank();
        assertThat(prevues.presences()).containsEntry(new RepasDate(jeu.debut, new TypeRepasId(jeu.diner)), ApprovisionnementJeuEssai.PRESENCES)
                .hasSize(2);
    }

    @Test
    void doitTaireLaPrevisionDUnSiteIllisibleOuDUnePeriodeHorsBornes() {
        // Act
        PresencesPublieesVue illisible = previsionsPubliees.presencesPrevues(locataire, "pas-un-site", jeu.debut, jeu.debut);

        // Assert
        assertThat(illisible.repas()).isEmpty();
        assertThat(illisible.typesRepasDesignes()).isFalse();
        assertThat(previsionsPubliees.presencesPrevues(locataire, null, jeu.debut, jeu.debut).repas()).isEmpty();
        assertThat(previsionsPubliees.presencesPrevues(locataire, jeu.cout.site.toString(), jeu.debut, jeu.debut.plusDays(31)).repas())
                .isEmpty();
        assertThat(previsionsPubliees.presencesPrevues(locataire, jeu.cout.site.toString(), jeu.debut, jeu.debut.minusDays(1)).repas())
                .isEmpty();
    }

    @Test
    void doitRendreLaCompositionDesRecettesActivesSeulement() {
        // Act
        Map<RecetteId, CompositionRecette> compositions = recettes.compositions(locataire, Set.of(new RecetteId(jeu.cout.saute),
                new RecetteId(jeu.cout.crepes)));

        // Assert
        assertThat(compositions).containsOnlyKeys(new RecetteId(jeu.cout.saute));
        assertThat(compositions.get(new RecetteId(jeu.cout.saute)).portionsBase()).isEqualTo(10);
        assertThat(compositions.get(new RecetteId(jeu.cout.saute)).ingredients()).hasSize(2);
        assertThat(recettes.compositions(locataire, Set.of())).isEmpty();
    }

    @Test
    void doitRendreLesDenreesEtLeursConversions() {
        // Act
        Map<DenreeId, ConversionsDenree> trouvees = denrees.denrees(locataire, Set.of(new DenreeId(jeu.cout.lait)));

        // Assert
        ConversionsDenree lait = trouvees.get(new DenreeId(jeu.cout.lait));
        assertThat(lait.unitePrincipale()).isEqualTo(new UniteId(jeu.cout.litre));
        assertThat(lait.enUnitePrincipale(new BigDecimal("300"), new UniteId(jeu.cout.ml)))
                .hasValueSatisfying(litres -> assertThat(litres).isEqualByComparingTo("0.3"));
        assertThat(denrees.denrees(locataire, Set.of())).isEmpty();
    }

    @Test
    void doitRendreLesOffresActivesEtPriseesDuFournisseur() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO catalogue.article_fournisseur (locataire_id, id, denree_id, fournisseur_id, code_produit, format,
                                                          unite_commande_id, facteur, est_actif)
                VALUES (:t, :id, :d, :f, 'N-SANS-PRIX', 'Sac', :t, 1, TRUE)
                """).param("t", jeu.locataire()).param("id", UUID.randomUUID()).param("d", jeu.cout.poulet).param("f", jeu.cout.nord).update();

        // Act
        Map<DenreeId, List<OffreFournisseur>> trouvees = offres.offres(locataire, new FournisseurId(jeu.cout.nord),
                Set.of(new DenreeId(jeu.cout.poulet), new DenreeId(jeu.cout.farine)), jeu.debut);

        // Assert
        assertThat(trouvees).containsOnlyKeys(new DenreeId(jeu.cout.poulet));
        assertThat(trouvees.get(new DenreeId(jeu.cout.poulet))).singleElement().satisfies(offre -> {
            assertThat(offre.prix()).isEqualByComparingTo("89.50");
            assertThat(offre.conditionnement().facteur()).isEqualByComparingTo("18");
        });
        assertThat(offres.offres(locataire, new FournisseurId(jeu.cout.nord), Set.of(), jeu.debut)).isEmpty();
    }

    @Test
    void doitRendreLesFournisseursQuiDesserventLeSiteParNom() {
        // Act
        List<FournisseurVue> desservant = fournisseurs.desservant(locataire, site, jeu.debut);

        // Assert
        assertThat(desservant).extracting(FournisseurVue::nom).containsExactly("Aliments Sud", "Distribution Nord");
        assertThat(fournisseurs.fournisseur(locataire, new FournisseurId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void doitTaireUnPartenaireQuiNEstPasFournisseur() {
        // Arrange
        UUID prestataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:t, :id, 'PRESTATAIRE', "
                + "'PREST', 'Traiteur')").param("t", jeu.locataire()).param("id", prestataire).update();

        // Act
        Optional<FournisseurVue> trouve = fournisseurs.fournisseur(locataire, new FournisseurId(prestataire));

        // Assert
        assertThat(trouve).isEmpty();
    }

    @Test
    void doitRendreLeSiteDuTenantSeulement() {
        // Act
        Optional<String> nom = sites.site(locataire, site).map(vue -> vue.nom());

        // Assert
        assertThat(nom).contains("CAMP");
        assertThat(sites.site(locataire, new SiteId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void doitNeRienRendreDUneDenreeSansMouvementAuStockTenu() {
        // Act
        Map<DenreeId, BigDecimal> disponibles = stocks.disponibles(locataire, site, Set.of(new DenreeId(jeu.cout.poulet)));

        // Assert
        assertThat(disponibles.getOrDefault(new DenreeId(jeu.cout.poulet), BigDecimal.ZERO)).isEqualByComparingTo("0");
        assertThat(stocks.estTenu()).isTrue();
    }

    @Test
    void doitNeRienAttendreSansDenreeOuPourUnePeriodePassee() {
        // Arrange
        PeriodeBesoins passee = new PeriodeBesoins(jeu.debut.minusDays(10), jeu.debut.minusDays(5));

        // Act
        Map<DenreeId, BigDecimal> attendues = enAttente.enAttente(locataire, site, Set.of(new DenreeId(jeu.cout.poulet)),
                new QuantitesEnAttente.Echeance(jeu.debut, passee));

        // Assert
        assertThat(attendues).isEmpty();
        assertThat(enAttente.enAttente(locataire, site, Set.of(), new QuantitesEnAttente.Echeance(jeu.debut, passee))).isEmpty();
    }
}
