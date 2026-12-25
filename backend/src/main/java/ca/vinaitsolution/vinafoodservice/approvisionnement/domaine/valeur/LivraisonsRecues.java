package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

/**
 * Ce que les réceptions attestées d'une commande disent de sa livraison (VF-91, VF-92) : reçue (une réception attestée sans reliquat
 * attendu, ou au reliquat soldé) ; partielle (une réception attestée laisse un reliquat attendu).
 */
public record LivraisonsRecues(boolean recue, boolean partielle) {

    public static final LivraisonsRecues AUCUNE = new LivraisonsRecues(false, false);
}
