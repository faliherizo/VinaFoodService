package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PrixFacturePilotageVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lignes des factures de plusieurs sites, datées sur des jours, rapprochées du prix convenu et rendues par site (couche anticorruption
 * vers la finance, VF-60) ; au-delà de la borne de la finance, la lecture échoue.
 */
public interface PrixFacturesPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 1 500 factures")
    Map<UUID, List<PrixFacturePilotageVue>> lignes(LocataireId locataire, CriteresJoursSites criteres);
}
