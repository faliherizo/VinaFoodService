package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesPrevuesVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ProductionObserveeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.SimulationTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.prevision.adaptateur.PresencesMenuAdaptateur;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.production.adaptateur.PertesMenuAdaptateur;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.ProductionPubliee;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PertesAgregeesVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionsServiesVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Couches anticorruption de la simulation (VF-20) vers les ports publiés de la prévision et de la production :
 * traduction des vues, cumul par clé, borne des faits lus.
 */
class SourcesSimulationAdaptateursTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final SiteId SITE = new SiteId(UUID.randomUUID());
    private static final LocalDate DEBUT = LocalDate.of(2026, 12, 7);
    private static final UUID DINER = UUID.randomUUID();
    private static final UUID POULET = UUID.randomUUID();
    private static final UUID RIZ = UUID.randomUUID();

    /** Production publiée fixée par l'essai ; retient la fenêtre demandée. */
    private static final class ProductionFixe implements ProductionPubliee {

        private final List<PortionsServiesVue> servies;
        private final List<PertesAgregeesVue> pertes;
        private final List<Fenetre> fenetres = new ArrayList<>();

        ProductionFixe(List<PortionsServiesVue> servies, List<PertesAgregeesVue> pertes) {
            this.servies = servies;
            this.pertes = pertes;
        }

        @Override
        public List<PortionsServiesVue> portionsServies(LocataireId locataire, Fenetre fenetre) {
            fenetres.add(fenetre);
            return servies;
        }

        @Override
        public List<PertesAgregeesVue> pertes(LocataireId locataire, Fenetre fenetre) {
            return pertes;
        }
    }

    private static PortionsServiesVue servies(UUID recette, String portions) {
        return new PortionsServiesVue(SITE.valeur(), DINER, recette, "Mets", new BigDecimal(portions));
    }

    private static PertesAgregeesVue perte(String nature, UUID objet, String portions) {
        return new PertesAgregeesVue(new PertesAgregeesVue.Lieu(SITE.valeur(), Optional.of(DINER)),
                new PertesAgregeesVue.Objet(nature, objet, "Objet"), new BigDecimal(portions),
                new PertesAgregeesVue.Valeur(Optional.empty(), false, 0), new PertesAgregeesVue.Classement(UUID.randomUUID(), UUID.randomUUID()));
    }

    @Test
    void doitTraduireLesPresencesPublieesEnCumulantUnMemeRepas() {
        // Arrange
        List<Object> demandes = new ArrayList<>();
        PresencesMenuAdaptateur presences = new PresencesMenuAdaptateur((locataire, site, du, au) -> {
            demandes.addAll(List.of(site, du, au));
            return new PresencesPublieesVue("contingents", true, List.of(new PresencesPublieesVue.Repas(DEBUT, DINER, 10),
                    new PresencesPublieesVue.Repas(DEBUT, DINER, 2), new PresencesPublieesVue.Repas(DEBUT.plusDays(1), DINER, 20)));
        });

        // Act
        PresencesPrevuesVue vue = presences.prevues(LOCATAIRE, SITE, new Horizon(DEBUT, 7));

        // Assert
        assertThat(vue.strategie()).isEqualTo("contingents");
        assertThat(vue.repas()).containsExactlyInAnyOrderEntriesOf(Map.of(
                new PresencesPrevues.RepasPrevu(DEBUT, new TypeRepasId(DINER)), 12,
                new PresencesPrevues.RepasPrevu(DEBUT.plusDays(1), new TypeRepasId(DINER)), 20));
        assertThat(demandes).containsExactly(SITE.valeur().toString(), DEBUT, DEBUT.plusDays(6));
    }

    @Test
    void doitRassemblerParMetsLesPortionsServiesEtLesPertesDesSeulsMets() {
        // Arrange
        ProductionFixe production = new ProductionFixe(List.of(servies(POULET, "10"), servies(POULET, "8"), servies(RIZ, "9.5")),
                List.of(perte("METS", POULET, "2"), perte("DENREE", RIZ, "4"), perte("METS", UUID.fromString(
                        "00000000-0000-4000-8000-0000000000ee"), "1")));
        PertesMenuAdaptateur pertes = new PertesMenuAdaptateur(production);

        // Act
        Map<RecetteId, ProductionObserveeVue> observees = pertes.observees(LOCATAIRE, SITE, DEBUT.minusDays(56), DEBUT.minusDays(1));

        // Assert
        assertThat(observees).containsExactlyInAnyOrderEntriesOf(Map.of(
                new RecetteId(POULET), new ProductionObserveeVue(new BigDecimal("18"), new BigDecimal("2")),
                new RecetteId(RIZ), new ProductionObserveeVue(new BigDecimal("9.5"), BigDecimal.ZERO),
                new RecetteId(UUID.fromString("00000000-0000-4000-8000-0000000000ee")),
                new ProductionObserveeVue(BigDecimal.ZERO, new BigDecimal("1"))));
        assertThat(production.fenetres).containsExactly(new ProductionPubliee.Fenetre(Set.of(SITE.valeur()), DEBUT.minusDays(56),
                DEBUT.minusDays(1)));
    }

    @Test
    void doitRefuserPlusDeFaitsDeProductionQueLaBorne() {
        // Arrange
        PertesMenuAdaptateur pertes = new PertesMenuAdaptateur(new ProductionFixe(
                Collections.nCopies(ProductionPubliee.FAITS_MAX + 1, servies(POULET, "1")), List.of()));

        // Act & Assert
        assertThatThrownBy(() -> pertes.observees(LOCATAIRE, SITE, DEBUT.minusDays(56), DEBUT.minusDays(1)))
                .isInstanceOf(SimulationTropVaste.class);
    }
}
