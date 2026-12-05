package ca.vinaitsolution.vinafoodservice.cout.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DenreesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursSite;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;
import ca.vinaitsolution.vinafoodservice.cout.application.port.SitesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.TypesPlatCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.DenreeCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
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
 * Couches anticorruption du coût sur PostgreSQL réel (VF-06) : fournisseurs du site nommés par l'organisation, offres des seuls
 * articles actifs ayant un prix, compositions des seules versions actives, denrées converties, types de plat du bottin.
 */
class AnticorruptionCoutTest extends IntegrationPostgres {

    @Autowired
    private FournisseursSite fournisseurs;

    @Autowired
    private OffresSite offres;

    @Autowired
    private CompositionsCout compositions;

    @Autowired
    private DenreesCout denrees;

    @Autowired
    private TypesPlatCout typesPlat;

    @Autowired
    private SitesCout sites;

    private CoutJeuEssai jeu;
    private LocataireId locataire;

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
    }

    @Test
    void doitNommerVideUnFournisseurQueLOrganisationNeConnaitPas() {
        // Arrange
        proprietaire().sql("DELETE FROM organisation.partenaire WHERE locataire_id = :t AND id = :f").param("t", jeu.locataire)
                .param("f", jeu.sud).update();

        // Act
        List<FournisseurSiteVue> lus = fournisseurs.fournisseurs(locataire, new SiteId(jeu.site), CoutJeuEssai.JOUR);

        // Assert
        assertThat(lus).containsExactly(new FournisseurSiteVue(jeu.sud, Optional.empty()),
                new FournisseurSiteVue(jeu.nord, Optional.of("Distribution Nord")));
    }

    @Test
    void doitOffrirLesSeulsArticlesActifsDesFournisseursDemandesQuiOntUnPrix() {
        // Act
        Map<DenreeId, List<Offre>> lues = offres.offres(locataire, new OffresSite.Criteres(Set.of(new FournisseurId(jeu.nord),
                new FournisseurId(jeu.sud)), Set.of(new DenreeId(jeu.poulet), new DenreeId(jeu.farine)), CoutJeuEssai.JOUR));

        // Assert
        assertThat(lues).containsOnlyKeys(new DenreeId(jeu.poulet));
        assertThat(lues.get(new DenreeId(jeu.poulet))).extracting(Offre::prix).map(BigDecimal::toPlainString)
                .containsExactlyInAnyOrder("89.5000", "52.0000");
    }

    @Test
    void doitNeRienOffrirSansFournisseur() {
        // Act
        Map<DenreeId, List<Offre>> lues = offres.offres(locataire, new OffresSite.Criteres(Set.of(), Set.of(new DenreeId(jeu.poulet)),
                CoutJeuEssai.JOUR));

        // Assert
        assertThat(lues).isEmpty();
    }

    @Test
    void doitRendreLesSeulesRecettesActivesDuType() {
        // Act
        Page<CompositionVue> page = compositions.actives(locataire, Optional.of(new TypePlatId(jeu.dessert)), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(CompositionVue::nom).containsExactly("Pouding");
        assertThat(page.elements().getFirst().ingredients()).containsExactly(new CompositionVue.Ingredient(1, jeu.lait,
                new BigDecimal("2.000"), jeu.unite));
    }

    @Test
    void doitRendreUnePageVideSansRecetteDuType() {
        // Act
        Page<CompositionVue> page = compositions.actives(locataire, Optional.of(new TypePlatId(UUID.randomUUID())), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(page.total()).isZero();
    }

    @Test
    void doitPublierLUnitePrincipaleEtLesConversionsDesDenrees() {
        // Act
        Map<DenreeId, DenreeCoutVue> lues = denrees.denrees(locataire, Set.of(new DenreeId(jeu.lait), new DenreeId(UUID.randomUUID())));

        // Assert
        assertThat(lues).containsOnlyKeys(new DenreeId(jeu.lait));
        assertThat(lues.get(new DenreeId(jeu.lait)).conversions().enUnitePrincipale(new BigDecimal("500"), jeu.ml)).get()
                .satisfies(litres -> assertThat(litres).isEqualByComparingTo("0.5"));
    }

    @Test
    void doitIgnorerUnTypeDePlatHorsDuCatalogueDesigne() {
        // Act
        boolean enVigueur = typesPlat.estEnVigueur(locataire, new TypePlatId(jeu.casserole));

        // Assert
        assertThat(enVigueur).isFalse();
    }

    @Test
    void doitConnaitreUnSiteDuTenantSansContrat() {
        // Act
        boolean existe = sites.existe(locataire, new SiteId(jeu.siteSansContrat));

        // Assert
        assertThat(existe).isTrue();
    }

    @Test
    void doitIgnorerUnSiteInconnuDuTenant() {
        // Act
        boolean existe = sites.existe(locataire, new SiteId(UUID.randomUUID()));

        // Assert
        assertThat(existe).isFalse();
    }
}
