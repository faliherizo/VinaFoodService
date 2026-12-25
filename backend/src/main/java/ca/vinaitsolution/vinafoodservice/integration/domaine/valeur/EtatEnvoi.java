package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/**
 * Envoi d'un bon par API : en attente (premier essai ou reprise planifiée), envoyé (accusé reçu), abandonné (essais épuisés), retiré
 * (bon remplacé par un avenant ou commande annulée avant l'accusé : il ne part plus ; VF-92).
 */
public enum EtatEnvoi {
    EN_ATTENTE,
    ENVOYE,
    ABANDONNE,
    RETIRE
}
