package ca.vinaitsolution.vinafoodservice.pilotage.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TraitementAnomalie;

/** Traitements des anomalies du tenant, en ajout seul. */
public interface TraitementsAnomaliesRepository {

    void ajouter(LocataireId locataire, TraitementAnomalie traitement);
}
