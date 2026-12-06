package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/** Envoi d'un bon par API : en attente (premier essai ou reprise planifiée), envoyé (accusé reçu), abandonné (essais épuisés). */
public enum EtatEnvoi {
    EN_ATTENTE,
    ENVOYE,
    ABANDONNE
}
