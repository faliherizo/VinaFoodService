package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BilanMetsPilotageVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bilans des mets produits de plusieurs sites, lus en une fois et rendus par site (couche anticorruption vers la production, VF-39) ;
 * un site sans production saisie est absent ; au-delà de la borne de la production, la lecture échoue.
 */
public interface BilansMetsPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 200 000 bilans de mets")
    Map<UUID, List<BilanMetsPilotageVue>> bilans(LocataireId locataire, CriteresJoursSites criteres);
}
