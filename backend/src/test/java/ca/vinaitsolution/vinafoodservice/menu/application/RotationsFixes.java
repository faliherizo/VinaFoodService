package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.RotationsSite;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CeduleCalageVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesJourVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Doublure des cédules d'un site : rotations et présences fixées par l'essai, quel que soit le site ou la date. */
final class RotationsFixes implements RotationsSite {

    private final List<CeduleCalageVue> rotations = new ArrayList<>();
    private final List<PresencesJourVue> presences = new ArrayList<>();

    /** Une cédule par séjour (jours présents), sept jours absents. */
    void sejours(Integer... joursPresents) {
        Arrays.stream(joursPresents).forEach(jours -> rotations.add(new CeduleCalageVue(UUID.randomUUID(), "Équipe " + jours, jours, 7)));
    }

    void presences(PresencesJourVue... jours) {
        presences.addAll(List.of(jours));
    }

    @Override
    public List<CeduleCalageVue> rotations(LocataireId locataire, SiteId site, LocalDate jour) {
        return List.copyOf(rotations);
    }

    @Override
    public List<PresencesJourVue> presences(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        return presences.stream().filter(jour -> !jour.jour().isBefore(du) && !jour.jour().isAfter(au)).toList();
    }
}
