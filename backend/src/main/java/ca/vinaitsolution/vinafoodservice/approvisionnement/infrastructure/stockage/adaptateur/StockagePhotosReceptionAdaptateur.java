package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.stockage.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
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
    public void deposer(BinairePhotoVue photo, byte[] octets) {
        binaires.deposer(cle(photo), octets, photo.typeMedia());
    }

    @Override
    public Optional<byte[]> lire(BinairePhotoVue photo) {
        return binaires.lire(cle(photo));
    }

    /** La clé, faite d'identifiants de longueur fixe, n'est le préfixe d'aucune autre. */
    @Override
    public void retirer(BinairePhotoVue photo) {
        binaires.retirerPrefixe(cle(photo));
    }

    @Override
    public void retirerTout(LocataireId locataire) {
        binaires.retirerPrefixe(prefixe(locataire));
    }

    static String cle(BinairePhotoVue photo) {
        return RACINE + "/" + photo.locataire() + "/" + photo.reception() + "/" + photo.id();
    }

    static String prefixe(LocataireId locataire) {
        return RACINE + "/" + locataire.valeur() + "/";
    }
}
