package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/** Confirme la réception du bon par le fournisseur, consignée par une personne du client (VF-92, origine interne). */
public record ConfirmerCommandeCommande(LocataireId locataire, CommandeId commande, VersionAgregat versionLue, Acteur auteur) {
}
