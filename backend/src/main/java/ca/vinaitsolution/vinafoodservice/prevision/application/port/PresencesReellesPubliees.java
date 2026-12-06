package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresenceReellePublieeVue;

import java.time.LocalDate;
import java.util.List;

/**
 * Port publié aux autres modules (VF-31, contrôles de cohérence EF-63) : les présences réelles en vigueur d'un site, repas par repas,
 * triées par jour. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne. Un site inconnu ou mal formé, une
 * période inversée ou de plus de {@value #JOURS_MAXIMUM} jours : aucune présence.
 */
public interface PresencesReellesPubliees {

    int JOURS_MAXIMUM = 121;

    @LectureComposeeBornee(borne = "≤ 121 jours d'un site, 25 000 présences au plus")
    List<PresenceReellePublieeVue> presencesReelles(LocataireId locataire, String site, LocalDate du, LocalDate au);
}
