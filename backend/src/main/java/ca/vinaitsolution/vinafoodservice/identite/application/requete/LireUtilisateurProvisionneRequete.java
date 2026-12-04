package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

/** Compte provisionné de cet identifiant (SCIM {@code GET /Users/{id}}). */
public record LireUtilisateurProvisionneRequete(LocataireId locataire, UtilisateurId utilisateur) {
}
