package ca.vinaitsolution.vinafoodservice.finance.infrastructure.stockage.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.StockageBinaires;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StockagePiecesJointes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;

import java.util.Optional;

/**
 * Pièces jointes des demandes dans le stockage de binaires (VF-41, ADR 0169), sous la clé {@code pieces-jointes/{tenant}/{demande}/
 * {pièce}} faite des seuls identifiants : le nom reçu n'y entre jamais, et le préfixe du tenant permet de tout retirer d'un coup.
 */
public class StockagePiecesJointesAdaptateur implements StockagePiecesJointes {

    static final String RACINE = "pieces-jointes";

    private final StockageBinaires binaires;

    public StockagePiecesJointesAdaptateur(StockageBinaires binaires) {
        this.binaires = binaires;
    }

    @Override
    public void deposer(PieceJointe piece, byte[] octets) {
        binaires.deposer(cle(piece), octets, piece.fichier().format().typeMedia());
    }

    @Override
    public Optional<byte[]> lire(PieceJointe piece) {
        return binaires.lire(cle(piece));
    }

    @Override
    public void retirerTout(LocataireId locataire) {
        binaires.retirerPrefixe(prefixe(locataire));
    }

    static String cle(PieceJointe piece) {
        return prefixe(piece.locataire()) + piece.demande().valeur() + "/" + piece.id().valeur();
    }

    static String prefixe(LocataireId locataire) {
        return RACINE + "/" + locataire.valeur() + "/";
    }
}
