package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;

import java.util.List;

/** Surplus de production d'un site encore utilisables au jour donné (couche anticorruption vers la production, VF-14). */
public interface SurplusPilotage {

    /** Surplus inscrits au plus tard ce jour et encore utilisables ce jour, par date limite croissante (les 100 premiers). */
    @LectureComposeeBornee(borne = "≤ 100 surplus d'un site")
    List<EcheanceAlerteVue> utilisables(LocataireId locataire, CriteresSurveillance.Echeances jour);
}
