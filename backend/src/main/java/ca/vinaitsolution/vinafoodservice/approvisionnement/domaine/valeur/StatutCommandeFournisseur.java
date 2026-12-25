package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

/**
 * Statut affiché d'une commande (VF-92, EF-37 ; ADR 0206), dérivé de son état enregistré, de l'échec de son envoi et des réceptions
 * attestées (VF-91) : la réception reste la seule source de « reçue ». Le filtre de la liste reproduit la même règle.
 */
public enum StatutCommandeFournisseur {
    BROUILLON,
    A_VALIDER,
    ENVOYEE,
    ENVOI_EN_ECHEC,
    CONFIRMEE,
    RECUE_PARTIELLEMENT,
    RECUE,
    ANNULEE;

    /**
     * Brouillon, à valider et annulée tels quels ; sinon reçue (une réception attestée sans reliquat attendu), reçue partiellement
     * (une réception attestée laisse un reliquat attendu), confirmée, envoi en échec, ou envoyée.
     */
    public static StatutCommandeFournisseur de(EtatCommandeFournisseur etat, boolean envoiEnEchec, LivraisonsCommande livraisons) {
        return switch (etat) {
            case BROUILLON -> BROUILLON;
            case A_VALIDER -> A_VALIDER;
            case ANNULEE -> ANNULEE;
            case ENVOYEE, CONFIRMEE -> emis(etat, envoiEnEchec, livraisons);
        };
    }

    private static StatutCommandeFournisseur emis(EtatCommandeFournisseur etat, boolean envoiEnEchec, LivraisonsCommande livraisons) {
        if (livraisons.recue()) {
            return RECUE;
        }
        if (livraisons.partielle()) {
            return RECUE_PARTIELLEMENT;
        }
        if (etat == EtatCommandeFournisseur.CONFIRMEE) {
            return CONFIRMEE;
        }
        return envoiEnEchec ? ENVOI_EN_ECHEC : ENVOYEE;
    }
}
