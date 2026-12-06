package ca.vinaitsolution.vinafoodservice.pilotage.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccuseAlerte;

/** Accusés des alertes du tenant, en ajout seul. */
public interface AccusesAlertesRepository {

    void ajouter(LocataireId locataire, AccuseAlerte accuse);
}
