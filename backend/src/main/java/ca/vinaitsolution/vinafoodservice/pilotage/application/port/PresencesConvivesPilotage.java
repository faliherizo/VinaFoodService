package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PresencesConvivesPilotageVue;

import java.util.Map;
import java.util.UUID;

/**
 * Présences de plusieurs sites sur des jours, lues en une fois (couche anticorruption vers la prévision, VF-51) : réelles, et prévues
 * pour les jours sans présence réelle (ADR 0179). Un site sans présence ni cédule est absent.
 */
public interface PresencesConvivesPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 366 jours ; une requête des présences réelles, une des cédules")
    Map<UUID, PresencesConvivesPilotageVue> presences(LocataireId locataire, CriteresJoursSites criteres);
}
