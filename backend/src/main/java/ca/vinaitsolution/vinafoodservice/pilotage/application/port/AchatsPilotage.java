package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AchatPilotageVue;

import java.util.List;

/**
 * Montants reçus d'une période (VF-51 ; couche anticorruption vers l'approvisionnement et le catalogue) : réceptions attestées,
 * livrées dans la période, valorisées au prix de la réception, agrégées par site, fournisseur et denrée, avec la famille d'aliments
 * de la denrée. Rend au plus {@value ProductionPilotage#FAITS_MAX} agrégats, plus un pour signaler le dépassement.
 */
public interface AchatsPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 20 000 agrégats (site, fournisseur, denrée) ; familles de ≤ 6 000 denrées")
    List<AchatPilotageVue> achats(LocataireId locataire, CriteresFenetre fenetre);
}
