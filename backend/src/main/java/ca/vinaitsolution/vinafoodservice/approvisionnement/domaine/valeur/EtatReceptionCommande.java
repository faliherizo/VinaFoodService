package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

/**
 * État de la réception d'une commande envoyée, tel que la liste le montre (VF-10, VF-91) : à recevoir, en cours (sa dernière réception),
 * reliquat attendu (dernière réception attestée, le reste à venir), attestée (reçue, ou soldée à l'attestation) ou reliquat soldé.
 */
public enum EtatReceptionCommande {
    A_RECEVOIR,
    EN_COURS,
    RELIQUAT_ATTENDU,
    ATTESTEE,
    RELIQUAT_SOLDE;

    /** État de la commande d'après sa dernière réception. */
    public static EtatReceptionCommande de(EtatReception etat, Reliquat reliquat) {
        if (etat == EtatReception.EN_COURS) {
            return EN_COURS;
        }
        return switch (reliquat) {
            case ATTENDU -> RELIQUAT_ATTENDU;
            case SOLDE -> RELIQUAT_SOLDE;
            case AUCUN -> ATTESTEE;
        };
    }
}
