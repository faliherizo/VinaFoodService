package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;

/** Suppression d'un groupe par le répertoire (SCIM {@code DELETE /Groups/{id}}) : ses membres perdent ses rôles. Journalisée. */
public record RetirerGroupeProvisionneCommande(LocataireId locataire, GroupeProvisionneId groupe, Acteur auteur) {
}
