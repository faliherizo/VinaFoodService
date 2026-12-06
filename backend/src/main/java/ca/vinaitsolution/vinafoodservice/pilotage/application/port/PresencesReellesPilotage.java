package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSite;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;

import java.util.List;

/** Présences réelles en vigueur d'un site, par jour et par repas (couche anticorruption vers la prévision ; ≤ 121 jours). */
public interface PresencesReellesPilotage {

    @LectureComposeeBornee(borne = "≤ 121 jours d'un site")
    List<ValeurRepasPilotageVue> presences(LocataireId locataire, CriteresJoursSite criteres);
}
