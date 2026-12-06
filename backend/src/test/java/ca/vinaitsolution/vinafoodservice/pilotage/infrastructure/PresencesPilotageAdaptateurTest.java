package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.prevision.adaptateur.PresencesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Présences prévues lues par le tableau de bord (VF-25) : somme des repas du jour ; un site sans prévision n'est pas compté. */
class PresencesPilotageAdaptateurTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 7);
    private static final UUID PREVU = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    private static final UUID SANS_PREVISION = UUID.fromString("00000000-0000-4000-8000-0000000000a2");

    @Test
    void doitSommerLesRepasDuJourEtOmettreUnSiteSansPrevision() {
        // Arrange
        PresencesPilotageAdaptateur adaptateur = new PresencesPilotageAdaptateur((locataire, site, du, au) ->
                new PresencesPublieesVue("MOYENNE", true, site.equals(PREVU.toString())
                        ? List.of(new PresencesPublieesVue.Repas(du, UUID.randomUUID(), 40),
                                new PresencesPublieesVue.Repas(au, UUID.randomUUID(), 35))
                        : List.of()));

        // Act
        List<DecompteSitePilotageVue> presences = adaptateur.presences(new LocataireId(UUID.randomUUID()), Set.of(PREVU, SANS_PREVISION),
                JOUR);

        // Assert
        assertThat(presences).containsExactly(new DecompteSitePilotageVue(PREVU, 75));
    }
}
