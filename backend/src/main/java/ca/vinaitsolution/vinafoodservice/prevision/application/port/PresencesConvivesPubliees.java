package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesConvivesPublieesVue;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux autres modules (VF-51, coût par convive) : les présences de plusieurs sites sur une période, lues en une fois
 * (VF-34b) — réelles, et prévues par les cédules des contingents pour les jours sans présence réelle (ADR 0179). Un site sans
 * présence réelle ni cédule est absent. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface PresencesConvivesPubliees {

    /** Au plus {@value #SITES_MAX} sites par lecture. */
    int SITES_MAX = 200;
    /** Au plus {@value #JOURS_MAXIMUM} jours : une année. */
    int JOURS_MAXIMUM = 366;

    /** @throws IllegalArgumentException au-delà de {@value #SITES_MAX} sites ou de {@value #JOURS_MAXIMUM} jours, ou période inversée */
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 366 jours ; une requête des présences réelles, une des cédules")
    Map<UUID, PresencesConvivesPublieesVue> presences(LocataireId locataire, Demande demande);

    /** Sites lus et jours, bornes incluses. */
    record Demande(Set<UUID> sites, LocalDate du, LocalDate au) {

        public Demande {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }
}
