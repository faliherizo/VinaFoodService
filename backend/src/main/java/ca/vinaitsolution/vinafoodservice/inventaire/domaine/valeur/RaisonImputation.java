package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

/**
 * Pourquoi la quantité d'un lot change (ADR 0132) : création du lot (entrée ou inscription d'un stock présent), mouvement du journal
 * consommé par péremption la plus proche, congélation (le stock passe du lot d'origine au lot congelé).
 */
public enum RaisonImputation {
    CREATION,
    MOUVEMENT,
    CONGELATION
}
