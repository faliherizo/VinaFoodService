package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;

import java.util.Optional;

/**
 * Binaire des pièces jointes des demandes (VF-41, ADR 0169) : fichiers sur le poste et en essai, stockage objet en exploitation ; le
 * choix est une donnée de configuration. Chaque binaire est désigné par le tenant, la demande et la pièce, jamais par un nom reçu.
 */
public interface StockagePiecesJointes {

    void deposer(PieceJointe piece, byte[] octets);

    /** Octets de la pièce ; vide si aucun binaire n'est déposé sous ce nom. */
    Optional<byte[]> lire(PieceJointe piece);

    /** Retire tous les binaires du tenant (destruction du tenant, ADR 0017). */
    void retirerTout(LocataireId locataire);
}
