package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.prevision.adaptateur.PresencesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Présences prévues lues par le tableau de bord (VF-25) : somme des repas du jour ; un site sans prévision n'est pas compté ; tous
 * les sites demandés en une lecture (VF-81).
 */
class PresencesPilotageAdaptateurTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 7);
    private static final UUID PREVU = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    private static final UUID SANS_PREVISION = UUID.fromString("00000000-0000-4000-8000-0000000000a2");
    private static final UUID NON_RENDU = UUID.fromString("00000000-0000-4000-8000-0000000000a3");

    private final List<Set<String>> lectures = new ArrayList<>();
    private final PresencesPilotageAdaptateur adaptateur = new PresencesPilotageAdaptateur((locataire, sites, du, au) -> {
        lectures.add(sites);
        return Map.of(PREVU.toString(), new PresencesPublieesVue("MOYENNE", true, List.of(new PresencesPublieesVue.Repas(du,
                        UUID.randomUUID(), 40), new PresencesPublieesVue.Repas(au, UUID.randomUUID(), 35))),
                SANS_PREVISION.toString(), new PresencesPublieesVue("MOYENNE", true, List.of()));
    });

    @Test
    void doitSommerLesRepasDuJourEtOmettreUnSiteSansPrevisionEnUneLecture() {
        // Act
        List<DecompteSitePilotageVue> presences = adaptateur.presences(new LocataireId(UUID.randomUUID()),
                Set.of(PREVU, SANS_PREVISION, NON_RENDU), JOUR);

        // Assert
        assertThat(presences).containsExactly(new DecompteSitePilotageVue(PREVU, 75));
        assertThat(lectures).containsExactly(Set.of(PREVU.toString(), SANS_PREVISION.toString(), NON_RENDU.toString()));
    }

    @Test
    void doitNeRienLireSansSite() {
        // Act
        List<DecompteSitePilotageVue> presences = adaptateur.presences(new LocataireId(UUID.randomUUID()), Set.of(), JOUR);

        // Assert
        assertThat(presences).isEmpty();
        assertThat(lectures).isEmpty();
    }
}
