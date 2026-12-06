package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/**
 * Constat de la comparaison d'un avis de livraison à sa commande (EF-41) : article conforme, quantité différente, article commandé
 * absent de l'avis, article substitué à un article commandé, article annoncé sans avoir été commandé.
 */
public enum TypeEcart {
    CONFORME,
    QUANTITE,
    MANQUANT,
    SUBSTITUTION,
    NON_COMMANDE
}
