package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.time.LocalDate;
import java.util.List;

/** Contingents présents sur un site un jour donné. */
public record JourPresenceVue(LocalDate jour, List<ContingentPresentVue> contingents) {

    public JourPresenceVue {
        contingents = List.copyOf(contingents);
    }
}
