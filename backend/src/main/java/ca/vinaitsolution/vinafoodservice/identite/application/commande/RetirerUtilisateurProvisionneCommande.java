package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

/** Suppression d'un compte par le répertoire (SCIM {@code DELETE /Users/{id}}) : il est désactivé, jamais effacé. Journalisée. */
public record RetirerUtilisateurProvisionneCommande(LocataireId locataire, UtilisateurId utilisateur, Acteur auteur) {
}
