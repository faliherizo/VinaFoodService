package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresenceReellePublieeVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Port publié aux autres modules (VF-31, contrôles de cohérence EF-63) : les présences réelles en vigueur de plusieurs sites, repas par
 * repas, lues en une requête (VF-34b, ADR 0163) et regroupées par site, chacune triée par jour. Aucune portée d'utilisateur n'est
 * appliquée : le lecteur vérifie la sienne. Un site inconnu ou mal formé est absent ; une période inversée ou de plus de
 * {@value #JOURS_MAXIMUM} jours : aucune présence.
 */
public interface PresencesReellesPubliees {

    int JOURS_MAXIMUM = 121;
    /** Présences lues au plus par site et par lecture. */
    int PRESENCES_MAX = 25_000;

    /** @throws IllegalArgumentException au-delà de {@value #PRESENCES_MAX} présences d'un site (jamais une lecture tronquée) */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 121 jours et 25 000 présences au plus")
    Map<String, List<PresenceReellePublieeVue>> presencesReelles(LocataireId locataire, Set<String> sites, LocalDate du, LocalDate au);
}
