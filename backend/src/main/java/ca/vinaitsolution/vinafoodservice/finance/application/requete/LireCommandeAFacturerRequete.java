package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Commande envoyée à facturer, par son numéro. */
public record LireCommandeAFacturerRequete(LocataireId locataire, String numero) {
}
