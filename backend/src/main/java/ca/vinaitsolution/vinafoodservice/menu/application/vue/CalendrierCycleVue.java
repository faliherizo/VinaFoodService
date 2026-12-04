package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.List;

/** Calendrier d'un cycle sur une période bornée, date par date. */
public record CalendrierCycleVue(List<JourCalendrierVue> jours) {

    public CalendrierCycleVue {
        jours = List.copyOf(jours);
    }
}
