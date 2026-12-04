package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.LocalDate;
import java.util.List;

/** Contingents présents sur le site un jour donné. */
public record PresencesJourVue(LocalDate jour, List<PresenceContingentVue> contingents) {

    public PresencesJourVue {
        contingents = List.copyOf(contingents);
    }
}
