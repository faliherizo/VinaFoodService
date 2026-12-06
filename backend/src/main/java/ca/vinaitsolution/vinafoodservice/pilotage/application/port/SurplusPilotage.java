package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Surplus de production de plusieurs sites encore utilisables au jour donné (couche anticorruption vers la production, VF-14). */
public interface SurplusPilotage {

    /**
     * Par site, les surplus inscrits au plus tard ce jour et encore utilisables ce jour, par date limite croissante (les 100 premiers),
     * lus en une fois (VF-34b) ; un site sans surplus est absent.
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 surplus")
    Map<UUID, List<EcheanceAlerteVue>> utilisables(LocataireId locataire, CriteresSurveillance.Echeances jour);
}
