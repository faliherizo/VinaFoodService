package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;

/** Organisation partenaire d'un utilisateur du tenant ; vide : il relève du donneur d'ordre. */
public interface AppartenanceOrganisationLecture {

    Optional<OrganisationPartenaireId> organisationDe(LocataireId locataire, UtilisateurId utilisateur);

    /** Lue à chaque requête pour résoudre la portée (jamais depuis le jeton). */
    Optional<OrganisationPartenaireId> organisationDuSujet(LocataireId locataire, String sujet);
}
