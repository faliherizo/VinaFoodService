package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSite;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;

import java.util.List;

/**
 * Portions servies d'un site, sommées par jour et par repas sur les mets servis (couche anticorruption vers la production ; au-delà
 * de 25 000 lignes de mets, la lecture échoue).
 */
public interface PortionsServiesPilotage {

    @LectureComposeeBornee(borne = "≤ 25 000 portions servies par mets d'un site")
    List<ValeurRepasPilotageVue> portions(LocataireId locataire, CriteresJoursSite criteres);
}
