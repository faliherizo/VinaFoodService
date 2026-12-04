package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/** Une date du calendrier d'un cycle : jour du cycle, journée d'exception, contingents présents et effectif prévu. */
public record JourCalendrierVue(LocalDate date, OptionalInt jourCycle, Optional<UUID> journeeThematiqueId,
                                List<PresenceContingentVue> contingents) {

    public JourCalendrierVue {
        contingents = List.copyOf(contingents);
    }

    /** Somme des effectifs des contingents présents. */
    public int effectifPrevu() {
        return contingents.stream().mapToInt(PresenceContingentVue::effectif).sum();
    }
}
