package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

/** Appartenance des utilisateurs du tenant aux organisations partenaires : une au plus par utilisateur. */
public interface AppartenanceOrganisationRepository {

    /** Crée l'appartenance ou remplace l'organisation de l'utilisateur. */
    void enregistrer(AppartenanceOrganisation appartenance);

    /** Sans effet si l'utilisateur n'appartient à aucune organisation partenaire. */
    void retirer(LocataireId locataire, UtilisateurId utilisateur);
}
