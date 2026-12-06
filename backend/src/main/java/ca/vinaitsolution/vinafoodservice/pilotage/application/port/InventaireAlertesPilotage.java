package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PositionAlerteVue;

import java.util.List;

/** Ce que l'inventaire d'un site donne à surveiller (couche anticorruption vers l'inventaire, VF-14). */
public interface InventaireAlertesPilotage {

    /** Lots en stock dont la péremption tombe au plus tard ce jour (les 100 premiers périmés). */
    @LectureComposeeBornee(borne = "≤ 100 lots d'un site")
    List<EcheanceAlerteVue> lots(LocataireId locataire, CriteresSurveillance.Echeances echeances);

    /** Produits au congélateur dont la date limite tombe au plus tard ce jour (les 100 premiers). */
    @LectureComposeeBornee(borne = "≤ 100 inscriptions du registre d'un site")
    List<EcheanceAlerteVue> congelations(LocataireId locataire, CriteresSurveillance.Echeances echeances);

    /** Positions des denrées suivies et de celles dont le dernier compte s'écarte d'au moins le pourcentage donné. */
    @LectureComposeeBornee(borne = "≤ 6 000 positions d'un site")
    List<PositionAlerteVue> positions(LocataireId locataire, CriteresSurveillance.Positions positions);
}
