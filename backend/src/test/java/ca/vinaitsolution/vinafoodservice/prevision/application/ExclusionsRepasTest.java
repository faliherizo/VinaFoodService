package ca.vinaitsolution.vinafoodservice.prevision.application;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.doublure.DonneesExcluesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.ExclusionsRepas;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Repas exclus des calculs lus une fois pour une période (EF-63, VF-39, ADR 0167) : aucune exclusion pour une période vide. */
class ExclusionsRepasTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId site = new SiteId(UUID.randomUUID());
    private final UUID diner = UUID.randomUUID();
    private final DonneesExcluesMemoire donnees = new DonneesExcluesMemoire()
            .exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, site.valeur(), JOUR, diner));

    private ExclusionsRepas lire(LocalDate du, LocalDate au) {
        return ExclusionsRepas.lire(donnees, new ExclusionsRepas.Cible(locataire, site), du, au);
    }

    @Test
    void doitNExclureQueLaNatureDuRepasEcarte() {
        // Act
        ExclusionsRepas exclusions = lire(JOUR, JOUR);

        // Assert
        assertThat(List.of(exclusions.presenceExclue(JOUR, diner), exclusions.productionExclue(JOUR, diner),
                exclusions.presenceExclue(JOUR.plusDays(1), diner))).containsExactly(true, false, false);
    }

    @Test
    void doitNeRienExclureNiInterrogerLePortPourUnePeriodeVide() {
        // Act
        ExclusionsRepas exclusions = lire(JOUR, JOUR.minusDays(1));

        // Assert
        assertThat(exclusions).isSameAs(ExclusionsRepas.aucune());
        assertThat(exclusions.presenceExclue(JOUR, diner)).isFalse();
        assertThat(donnees.demandes).isEmpty();
    }

    @Test
    void doitLireEnUneFoisLesExclusionsDeChaqueSiteSansMelangerLesSites() {
        // Arrange
        SiteId chantier = new SiteId(UUID.randomUUID());
        SiteId sansExclusion = new SiteId(UUID.randomUUID());
        donnees.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, chantier.valeur(), JOUR, diner));

        // Act
        Map<SiteId, ExclusionsRepas> parSite = ExclusionsRepas.lireSites(donnees, new ExclusionsRepas.Cibles(locataire,
                Set.of(site, chantier, sansExclusion)), JOUR, JOUR);

        // Assert
        assertThat(parSite).containsOnlyKeys(site, chantier);
        assertThat(List.of(parSite.get(site).presenceExclue(JOUR, diner), parSite.get(site).productionExclue(JOUR, diner),
                parSite.get(chantier).presenceExclue(JOUR, diner), parSite.get(chantier).productionExclue(JOUR, diner)))
                .containsExactly(true, false, false, true);
        assertThat(donnees.demandes).singleElement().satisfies(demande -> assertThat(demande.sites())
                .containsExactlyInAnyOrder(site.valeur(), chantier.valeur(), sansExclusion.valeur()));
    }

    @Test
    void doitNeRienLirePourDesSitesSurUnePeriodeInversee() {
        // Act
        Map<SiteId, ExclusionsRepas> periodeVide = ExclusionsRepas.lireSites(donnees, new ExclusionsRepas.Cibles(locataire,
                Set.of(site)), JOUR, JOUR.minusDays(1));

        // Assert
        assertThat(periodeVide).isEmpty();
        assertThat(donnees.demandes).isEmpty();
    }

    @Test
    void doitNeRienLireSansSite() {
        // Act
        Map<SiteId, ExclusionsRepas> sansSite = ExclusionsRepas.lireSites(donnees, new ExclusionsRepas.Cibles(locataire, Set.of()),
                JOUR, JOUR);

        // Assert
        assertThat(sansSite).isEmpty();
        assertThat(donnees.demandes).isEmpty();
    }
}
