package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentPresentVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.JourPresenceVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.RotationVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ContingentRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur.CedulesSiteAdaptateur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Port publié des cédules d'un site (VF-07a, CA-4) et de plusieurs sites (VF-81), sur doublures : présences et rotations calculées par le domaine. */
class CedulesSiteAdaptateurTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ContingentRepositoryMemoire memoire = new ContingentRepositoryMemoire();
    private final CedulesSiteAdaptateur adaptateur = new CedulesSiteAdaptateur(memoire, memoire);
    private final SiteId camp = PrevisionFabrique.site();
    private final Contingent construction = PrevisionFabrique.contingent(locataire, "Construction", 120);

    @Test
    void doitRendreLesRotationsEnVigueurDuSite() {
        // Arrange
        memoire.ajouter(construction);
        memoire.ajouter(PrevisionFabrique.cedule(construction, camp, "14-7", "2026-11-02"));
        memoire.ajouter(PrevisionFabrique.cedule(construction, camp, "21-7", "2027-01-04"));

        // Act
        List<RotationVue> rotations = adaptateur.rotations(locataire, camp.valeur().toString(), LocalDate.parse("2026-12-01"));

        // Assert
        assertThat(rotations).containsExactly(new RotationVue(construction.id().valeur(), "Construction", 120, 14, 7));
    }

    @Test
    void doitRendreLesContingentsPresentsJourParJour() {
        // Arrange
        memoire.ajouter(construction);
        memoire.ajouter(PrevisionFabrique.cedule(construction, camp, "1-1", "2026-11-02"));

        // Act
        List<JourPresenceVue> presences = adaptateur.presences(locataire, camp.valeur().toString(), LocalDate.parse("2026-11-01"),
                LocalDate.parse("2026-11-03"));

        // Assert
        ContingentPresentVue present = new ContingentPresentVue(construction.id().valeur(), "Construction", 120);
        assertThat(presences).containsExactly(new JourPresenceVue(LocalDate.parse("2026-11-01"), List.of()),
                new JourPresenceVue(LocalDate.parse("2026-11-02"), List.of(present)),
                new JourPresenceVue(LocalDate.parse("2026-11-03"), List.of()));
    }

    @Test
    void doitIgnorerUneCeduleDontLeContingentNEstPasLu() {
        // Arrange
        memoire.ajouter(PrevisionFabrique.cedule(construction, camp, "14-7", "2026-11-02"));

        // Act
        List<RotationVue> rotations = adaptateur.rotations(locataire, camp.valeur().toString(), LocalDate.parse("2026-12-01"));

        // Assert
        assertThat(rotations).isEmpty();
    }

    @Test
    void doitIgnorerUnPresentDontLeContingentNEstPasLu() {
        // Arrange
        memoire.ajouter(PrevisionFabrique.cedule(construction, camp, "14-7", "2026-11-02"));

        // Act
        List<JourPresenceVue> presences = adaptateur.presences(locataire, camp.valeur().toString(), LocalDate.parse("2026-11-02"),
                LocalDate.parse("2026-11-02"));

        // Assert
        assertThat(presences).singleElement().extracting(JourPresenceVue::contingents).isEqualTo(List.of());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "pas-un-uuid")
    void doitNeRienRendrePourUnSiteIllisible(String site) {
        // Act
        List<RotationVue> rotations = adaptateur.rotations(locataire, site, LocalDate.parse("2026-12-01"));

        // Assert
        assertThat(rotations).isEmpty();
    }

    @Test
    void doitNeRendreAucunePresencePourUnSiteIllisible() {
        // Act
        List<JourPresenceVue> presences = adaptateur.presences(locataire, "pas-un-uuid", LocalDate.parse("2026-11-01"),
                LocalDate.parse("2026-11-03"));

        // Assert
        assertThat(presences).isEmpty();
    }

    @Test
    void doitRendreEnUneFoisLesPresencesDeChaqueSiteBienFormeCommeSiteParSite() {
        // Arrange
        SiteId chantier = PrevisionFabrique.site();
        SiteId sansCedule = PrevisionFabrique.site();
        memoire.ajouter(construction);
        memoire.ajouter(PrevisionFabrique.cedule(construction, camp, "1-1", "2026-11-02"));
        memoire.ajouter(PrevisionFabrique.cedule(construction, chantier, "1-1", "2026-11-01"));
        Set<String> sites = new HashSet<>(Set.of(camp.valeur().toString(), chantier.valeur().toString(), sansCedule.valeur().toString(),
                "pas-un-uuid"));
        sites.add(null);
        LocalDate du = LocalDate.parse("2026-11-01");
        LocalDate au = LocalDate.parse("2026-11-03");

        // Act
        Map<String, List<JourPresenceVue>> presences = adaptateur.presencesDesSites(locataire, sites, du, au);

        // Assert
        assertThat(presences).containsOnlyKeys(camp.valeur().toString(), chantier.valeur().toString(), sansCedule.valeur().toString());
        presences.forEach((site, jours) -> assertThat(jours).isEqualTo(adaptateur.presences(locataire, site, du, au)));
        assertThat(presences.get(chantier.valeur().toString()).getFirst().contingents()).hasSize(1);
    }

    @Test
    void doitNeRienLirePourDesSitesTousIllisibles() {
        // Act
        Map<String, List<JourPresenceVue>> presences = adaptateur.presencesDesSites(locataire, Set.of("pas-un-uuid"),
                LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-03"));

        // Assert
        assertThat(presences).isEmpty();
    }
}
