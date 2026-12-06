package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;

/** Journal des échanges avec les fournisseurs (VF-28), en ajout seul. */
public interface EchangeRepository {

    void consigner(LocataireId locataire, Echange echange);
}
