package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;

/**
 * Indicateurs retenus par le tenant pour ses tableaux de bord, dans l'ordre choisi (couche anticorruption vers la composition du
 * tableau de bord du socle, au plus 12 noms) ; la composition par défaut sans enregistrement.
 */
public interface CompositionPilotage {

    @ReferentielBorne
    List<String> retenus(LocataireId locataire);
}
