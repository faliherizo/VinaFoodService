package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PrestatairePilotageVue;

import java.time.LocalDate;
import java.util.List;

/** Prestataire affecté à chaque site un jour donné ; un site sans prestataire est absent (couche anticorruption, ≤ 200). */
public interface PrestatairesPilotage {

    @ReferentielBorne
    List<PrestatairePilotageVue> prestataires(LocataireId locataire, LocalDate jour);
}
