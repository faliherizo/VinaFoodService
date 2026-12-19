package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Passage planifié de la file de reprise des imputations d'un tenant (VF-41). */
public record ReprendreImputationsCommande(LocataireId locataire) {
}
