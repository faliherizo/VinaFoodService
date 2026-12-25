package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DecoupagePrestataires;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ParametresRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periodicite;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancPilotage;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Découpage des périodes en tranches de prestataire (VF-98, ADR 0207) : lecture des affectations et noms publiés. */
class DecoupagePrestatairesTest {

    private static final Periode OCTOBRE = new Periode(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    private final BancPilotage banc = new BancPilotage();
    private final ParametresRapport parPrestataire = new ParametresRapport(TypeRapport.SERVI, Periodicite.MENSUELLE,
            new ParametresRapport.Periodes(OCTOBRE, Optional.empty()), AxeConsolidation.PRESTATAIRE, Optional.empty());

    @Test
    void doitNeLireAucuneAffectationSansSite() {
        // Arrange
        DecoupagePrestataires decoupage = banc.decoupage();

        // Act
        DecoupagePrestataires.Decoupage decoupe = decoupage.decouper(banc.locataire, parPrestataire, Set.of());

        // Assert
        assertThat(banc.intervallesAffectations).isEmpty();
        assertThat(decoupe.a()).isEmpty();
    }

    @Test
    void doitNeNommerQueLesPrestatairesDesTranchesRetenues() {
        // Arrange
        UUID nordique = UUID.randomUUID();
        banc.affectations.add(new AffectationPilotageVue(banc.cafeteria, nordique, "Nordique", LocalDate.of(2020, 1, 1),
                Optional.empty()));
        banc.part = new PartBudget.DuPrestataire(nordique);
        DecoupagePrestataires decoupage = banc.decoupage();

        // Act
        DecoupagePrestataires.Decoupage decoupe = decoupage.decouper(banc.locataire, parPrestataire, Set.of(banc.camp, banc.cafeteria));

        // Assert
        assertThat(decoupe.noms()).containsExactlyEntriesOf(Map.of(nordique, "Nordique"));
    }
}
