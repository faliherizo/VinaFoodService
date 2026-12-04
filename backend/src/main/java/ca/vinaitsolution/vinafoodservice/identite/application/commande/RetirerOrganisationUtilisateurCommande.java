package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

public record RetirerOrganisationUtilisateurCommande(LocataireId locataire, UtilisateurId utilisateur) {
}
