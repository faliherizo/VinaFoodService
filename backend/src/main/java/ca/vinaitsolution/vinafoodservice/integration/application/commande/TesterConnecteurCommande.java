package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

/** Essai de connexion du connecteur d'un fournisseur. */
public record TesterConnecteurCommande(LocataireId locataire, FournisseurId fournisseur) {
}
