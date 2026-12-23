package ca.vinaitsolution.vinafoodservice.cout.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsHistoriques;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursDesSites;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Coûts datés publiés pour plusieurs sites (VF-81, ADR 0163) sur PostgreSQL réel : chaque site chiffré sur les offres de ses seuls
 * fournisseurs, comme s'il était demandé seul ; un nombre de requêtes qui ne dépend pas du nombre de sites ; tenant isolé.
 */
class CoutsHistoriquesPostgresTest extends IntegrationPostgres {

    @Autowired
    private CoutsHistoriques couts;

    @Autowired
    private FournisseursDesSites fournisseurs;

    @Autowired
    private EntityManagerFactory fabrique;

    @Autowired
    private Horloge horloge;

    private CoutJeuEssai jeu;
    private LocataireId locataire;

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
    }

    @Test
    void doitChiffrerChaqueSiteCommeSIlEtaitDemandeSeul() {
        // Arrange
        Set<UUID> recettes = Set.of(jeu.saute, jeu.pouletCreme, jeu.pouding);
        Map<UUID, Set<UUID>> parSite = Map.of(jeu.site, recettes, jeu.autreSite, recettes, jeu.siteSansContrat, recettes);

        // Act
        Map<UUID, List<CoutPublieVue>> ensemble = couts.coutsDesSites(locataire, demande(parSite));

        // Assert
        assertThat(ensemble).containsOnlyKeys(jeu.site, jeu.autreSite, jeu.siteSansContrat);
        ensemble.forEach((site, chiffres) -> assertThat(trier(chiffres))
                .isEqualTo(trier(couts.coutsDesSites(locataire, demande(Map.of(site, recettes))).get(site))));
        assertThat(trier(ensemble.get(jeu.site))).extracting(CoutPublieVue::coutParPortion)
                .isNotEqualTo(trier(ensemble.get(jeu.autreSite)).stream().map(CoutPublieVue::coutParPortion).toList());
        assertThat(ensemble.get(jeu.siteSansContrat)).isNotEmpty().allSatisfy(cout -> assertThat(cout.estPartiel()).isTrue());
    }

    @Test
    void doitLireAutantDeRequetesPourUnSiteQuePourTrois() {
        // Arrange
        Set<UUID> recettes = Set.of(jeu.saute, jeu.pouletCreme, jeu.pouding);
        long pourUn = requetes(() -> couts.coutsDesSites(locataire, demande(Map.of(jeu.site, recettes))));

        // Act
        long pourTrois = requetes(() -> couts.coutsDesSites(locataire, demande(Map.of(jeu.site, recettes, jeu.autreSite, recettes,
                jeu.siteSansContrat, recettes))));

        // Assert
        assertThat(pourTrois).isEqualTo(pourUn);
    }

    @Test
    void doitRegrouperParSiteLesFournisseursEnUneLecture() {
        // Act
        Map<SiteId, Set<FournisseurId>> lus = fournisseurs.fournisseurs(locataire, Set.of(new SiteId(jeu.site),
                new SiteId(jeu.autreSite), new SiteId(jeu.siteSansContrat)), CoutJeuEssai.JOUR);

        // Assert
        assertThat(lus).isEqualTo(Map.of(new SiteId(jeu.site), Set.of(new FournisseurId(jeu.nord), new FournisseurId(jeu.sud)),
                new SiteId(jeu.autreSite), Set.of(new FournisseurId(jeu.horsSite))));
    }

    @Test
    void doitNeRienRendreDesFournisseursDUnAutreTenant() {
        // Act
        Map<SiteId, Set<FournisseurId>> autreTenant = fournisseurs.fournisseurs(new LocataireId(UUID.randomUUID()),
                Set.of(new SiteId(jeu.site)), CoutJeuEssai.JOUR);

        // Assert
        assertThat(autreTenant).isEmpty();
    }

    @Test
    void doitNeRienLireSansSite() {
        // Act
        Map<SiteId, Set<FournisseurId>> sansSite = fournisseurs.fournisseurs(locataire, Set.of(), CoutJeuEssai.JOUR);

        // Assert
        assertThat(sansSite).isEmpty();
    }

    private long requetes(Supplier<Map<UUID, List<CoutPublieVue>>> lecture) {
        Statistics mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
        long avant = mesures.getPrepareStatementCount();
        lecture.get();
        long apres = mesures.getPrepareStatementCount();
        mesures.setStatisticsEnabled(false);
        return apres - avant;
    }

    /** Versions et prix du jour : les versions du jeu sont activées à l'instant de sa préparation. */
    private CoutsHistoriques.DemandeSites demande(Map<UUID, Set<UUID>> recettes) {
        return new CoutsHistoriques.DemandeSites(horloge.aujourdhui(), horloge.aujourdhui(), recettes);
    }

    private static List<CoutPublieVue> trier(List<CoutPublieVue> chiffres) {
        return chiffres.stream().sorted(Comparator.comparing(CoutPublieVue::recetteId)).toList();
    }
}
