package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.stockage.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.StockageBinaires;

import java.util.Optional;

/**
 * Photos de non-conformité dans le stockage de binaires (VF-91, ADR 0203), sous la clé {@code photos-reception/{tenant}/{réception}/
 * {photo}} faite des seuls identifiants : aucun nom reçu n'y entre, et le préfixe du tenant permet de tout retirer d'un coup.
 */
public class StockagePhotosReceptionAdaptateur implements StockagePhotosReception {

    static final String RACINE = "photos-reception";

    private final StockageBinaires binaires;

    public StockagePhotosReceptionAdaptateur(StockageBinaires binaires) {
        this.binaires = binaires;
    }

    @Override
    public void deposer(PhotoNonConformite photo, byte[] octets) {
        binaires.deposer(cle(photo), octets, photo.fichier().format().typeMedia());
    }

    @Override
    public Optional<byte[]> lire(PhotoNonConformite photo) {
        return binaires.lire(cle(photo));
    }

    @Override
    public void retirerTout(LocataireId locataire) {
        binaires.retirerPrefixe(prefixe(locataire));
    }

    static String cle(PhotoNonConformite photo) {
        return prefixe(photo.locataire()) + photo.reception().valeur() + "/" + photo.id().valeur();
    }

    static String prefixe(LocataireId locataire) {
        return RACINE + "/" + locataire.valeur() + "/";
    }
}
