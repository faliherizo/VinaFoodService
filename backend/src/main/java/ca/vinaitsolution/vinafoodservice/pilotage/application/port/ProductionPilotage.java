package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MetsServiVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;

import java.util.List;

/**
 * Portions servies et pertes en vigueur agrégées sur une période (couche anticorruption vers la production). Chaque lecture rend au
 * plus {@value #FAITS_MAX} agrégats, plus un pour signaler le dépassement.
 */
public interface ProductionPilotage {

    int FAITS_MAX = 20_000;

    List<MetsServiVue> servis(LocataireId locataire, CriteresFenetre fenetre);

    List<PerteObjetVue> pertes(LocataireId locataire, CriteresFenetre fenetre);
}
