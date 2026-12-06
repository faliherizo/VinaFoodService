package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EtatInventairePilotageVue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** État de l'inventaire de sites (couche anticorruption vers l'inventaire) : valeur et denrées à surveiller ; un par site demandé. */
public interface InventairePilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions et derniers comptes")
    List<EtatInventairePilotageVue> etats(LocataireId locataire, Set<UUID> sites);
}
