package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Purge des binaires des pièces jointes d'un tenant détruit (VF-41, ADR 0017). */
public record PurgerPiecesJointesTenantCommande(LocataireId locataire) {
}
