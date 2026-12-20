package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Canal par lequel la réponse du fournisseur à une demande est parvenue (ADR 0174) : consignée par l'acheteur, ou donnée par le
 * fournisseur lui-même dans le portail. Le serveur le déduit de la portée résolue de l'appelant, jamais du corps de la requête.
 */
public enum CanalRepondant {
    CONSIGNEE,
    PORTAIL_FOURNISSEUR;

    /** Portail pour un appelant rattaché à un fournisseur ; consignation pour tout autre périmètre. */
    public static CanalRepondant de(PerimetreControle perimetre) {
        return perimetre.nature() == PerimetreControle.Nature.FOURNISSEUR ? PORTAIL_FOURNISSEUR : CONSIGNEE;
    }
}
