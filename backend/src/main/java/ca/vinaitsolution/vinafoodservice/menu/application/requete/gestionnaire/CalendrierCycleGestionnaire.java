package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.RotationsSite;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.CalendrierCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CalendrierCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourCalendrierVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeExceptionVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresenceContingentVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesJourVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Calendrier d'un cycle (VF-07b, CA-10) : date par date, le jour du cycle, sa journée d'exception et les contingents présents
 * sur le site selon leurs cédules.
 */
public class CalendrierCycleGestionnaire {

    static final int JOURS_MAXIMUM = 62;
    static final String PERIODE_INVALIDE = "menu.calendrier.periode-invalide";

    private final CycleMenusLecture lecture;
    private final RotationsSite rotations;
    private final PorteeUtilisateur portee;

    public CalendrierCycleGestionnaire(CycleMenusLecture lecture, RotationsSite rotations, PorteeUtilisateur portee) {
        this.lecture = lecture;
        this.rotations = rotations;
        this.portee = portee;
    }

    @LectureComposeeBornee(borne = "période de 1 à 62 jours ; cédules du site bornées à 1 000, contingents à 200")
    public CalendrierCycleVue traiter(CalendrierCycleRequete requete) {
        LocalDate du = requete.du().orElseThrow(() -> ValidationEchouee.surLeChamp("du", PERIODE_INVALIDE));
        LocalDate au = requete.au().orElseThrow(() -> ValidationEchouee.surLeChamp("au", PERIODE_INVALIDE));
        long jours = ChronoUnit.DAYS.between(du, au) + 1;
        if (jours < 1 || jours > JOURS_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("au", PERIODE_INVALIDE);
        }
        CycleDetailVue cycle = lecture.cycle(requete.locataire(), requete.cycle())
                .filter(trouve -> portee.autorise(PermissionMenu.LIRE.code(), trouve.cycle().siteId().toString()))
                .orElseThrow(CycleIntrouvable::new);
        Map<LocalDate, List<PresenceContingentVue>> presents = rotations.presences(requete.locataire(),
                        new SiteId(cycle.cycle().siteId()), du, au)
                .stream().collect(Collectors.toMap(PresencesJourVue::jour, PresencesJourVue::contingents));
        DureeCycle duree = new DureeCycle(cycle.cycle().dureeJours());
        Map<Integer, UUID> exceptions = cycle.exceptions().stream()
                .collect(Collectors.toMap(JourneeExceptionVue::jour, JourneeExceptionVue::journeeThematiqueId));
        return new CalendrierCycleVue(du.datesUntil(au.plusDays(1)).map(date -> {
            OptionalInt jourCycle = duree.jourDuCycle(cycle.cycle().debut(), date);
            Optional<UUID> exception = jourCycle.isPresent() ? Optional.ofNullable(exceptions.get(jourCycle.getAsInt()))
                    : Optional.empty();
            return new JourCalendrierVue(date, jourCycle, exception, presents.getOrDefault(date, List.of()));
        }).toList());
    }
}
