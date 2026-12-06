package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Portions servies de plusieurs sites, sommées par jour et par repas sur les mets servis, lues en une fois et rendues par site
 * (couche anticorruption vers la production, VF-34b ; au-delà de 25 000 lignes de mets d'un site, la lecture échoue) ; un site sans
 * service saisi est absent.
 */
public interface PortionsServiesPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 25 000 portions servies par mets")
    Map<UUID, List<ValeurRepasPilotageVue>> portions(LocataireId locataire, CriteresJoursSites criteres);
}
