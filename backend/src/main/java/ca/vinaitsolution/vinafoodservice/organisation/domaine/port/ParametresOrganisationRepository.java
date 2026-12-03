package ca.vinaitsolution.vinafoodservice.organisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;

/** Un seul jeu de paramètres par tenant ; un tenant sans paramètres reçoit les paramètres initiaux. */
public interface ParametresOrganisationRepository {

    ParametresOrganisation charger(LocataireId locataire);

    void enregistrer(ParametresOrganisation parametres);
}
