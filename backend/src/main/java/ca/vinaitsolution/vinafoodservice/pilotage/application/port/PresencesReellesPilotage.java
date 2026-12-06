package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Présences réelles en vigueur de plusieurs sites, par jour et par repas, lues en une fois et rendues par site (couche anticorruption
 * vers la prévision, VF-34b ; ≤ 121 jours) ; un site sans présence est absent.
 */
public interface PresencesReellesPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 121 jours")
    Map<UUID, List<ValeurRepasPilotageVue>> presences(LocataireId locataire, CriteresJoursSites criteres);
}
