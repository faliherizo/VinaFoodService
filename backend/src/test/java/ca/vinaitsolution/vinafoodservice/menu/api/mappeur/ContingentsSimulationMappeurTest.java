package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.menu.api.dto.ContingentSimuleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.SimulationReponse;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SimulationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contingents présents sur la période, publiés avec la simulation (VF-42) : le client y choisit celui dont il varie les présences. */
class ContingentsSimulationMappeurTest {

    private static final UUID EQUIPE_A = UUID.randomUUID();
    private static final UUID EQUIPE_B = UUID.randomUUID();

    @Test
    void doitPublierLIdentifiantEtLeNomDeChaqueContingentDansLeurOrdre() {
        // Arrange
        SimulationVue vue = new SimulationVue(new SimulationVue.Contexte(new SimulationVue.CycleSimule(UUID.randomUUID(), 2, "BROUILLON",
                true), new Horizon(LocalDate.of(2026, 12, 7), 7), Instant.parse("2026-12-05T15:00:00Z"), false,
                new SimulationVue.Partiels(false, false, false, false), Optional.empty()), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(new SimulationVue.ContingentSimule(EQUIPE_B, "Équipe B"),
                        new SimulationVue.ContingentSimule(EQUIPE_A, "Équipe A")));

        // Act
        SimulationReponse reponse = SimulationMappeur.simulation(vue);

        // Assert
        assertThat(reponse.contingents()).containsExactly(new ContingentSimuleReponse(EQUIPE_B, "Équipe B"),
                new ContingentSimuleReponse(EQUIPE_A, "Équipe A"));
    }
}
