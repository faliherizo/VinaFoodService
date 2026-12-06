package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

/** Tirage à la demande de la liste de prix d'un fournisseur par son connecteur (EF-09). */
public record TirerListePrixCommande(LocataireId locataire, FournisseurId fournisseur, Acteur auteur) {
}
