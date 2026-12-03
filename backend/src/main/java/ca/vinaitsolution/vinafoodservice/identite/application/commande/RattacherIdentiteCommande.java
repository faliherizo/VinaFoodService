package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

/** Rattachement d'une identité du fournisseur du tenant à un compte, par l'administrateur. */
public record RattacherIdentiteCommande(LocataireId locataire, UtilisateurId utilisateur, String sujetExterne) {
}
