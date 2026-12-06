package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PositionAlerteVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ce que l'inventaire de plusieurs sites donne à surveiller (couche anticorruption vers l'inventaire, VF-14) : chaque lecture couvre
 * tous les sites demandés en une fois (VF-34b, ADR 0163) et rend ses lignes par site ; un site sans ligne est absent.
 */
public interface InventaireAlertesPilotage {

    /** Par site, les lots en stock dont la péremption tombe au plus tard ce jour (les 100 premiers périmés). */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 lots")
    Map<UUID, List<EcheanceAlerteVue>> lots(LocataireId locataire, CriteresSurveillance.Echeances echeances);

    /** Par site, les produits au congélateur dont la date limite tombe au plus tard ce jour (les 100 premiers). */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 inscriptions du registre")
    Map<UUID, List<EcheanceAlerteVue>> congelations(LocataireId locataire, CriteresSurveillance.Echeances echeances);

    /** Par site, les positions des denrées suivies et de celles dont le dernier compte s'écarte d'au moins le pourcentage donné. */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions")
    Map<UUID, List<PositionAlerteVue>> positions(LocataireId locataire, CriteresSurveillance.Positions positions);
}
