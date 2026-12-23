package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * Port publié aux lectures composées (VF-81, ADR 0163) : les présences prévues de plusieurs sites sur la même période, lues en une
 * fois — paramètres, types de repas, cédules, présences réelles, exclusions et facteurs une seule fois chacun pour tous les sites.
 * Pour chaque site bien formé, la même vue que {@link PrevisionsPubliees#presencesPrevues} ; un site mal formé est ignoré ; une
 * période invalide (inversée ou de plus de {@value PrevisionsPubliees#JOURS_MAXIMUM} jours) ne rend aucun site. Aucune portée
 * d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface PrevisionsDesSitesPubliees {

    /** Sites prévus au plus par lecture. */
    int SITES_MAX = 200;

    /** @throws IllegalArgumentException au-delà de {@value #SITES_MAX} sites (jamais une lecture tronquée) */
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 31 jours ; chaque source de la prévision lue une fois pour tous les sites")
    Map<String, PresencesPublieesVue> presencesPrevues(LocataireId locataire, Set<String> sites, LocalDate du, LocalDate au);
}
