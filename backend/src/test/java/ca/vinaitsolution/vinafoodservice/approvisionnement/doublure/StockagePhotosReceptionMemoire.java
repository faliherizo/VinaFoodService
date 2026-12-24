package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Binaires des photos de non-conformité en mémoire, par photo (contrat partagé avec l'adaptateur du stockage de binaires). */
public final class StockagePhotosReceptionMemoire implements StockagePhotosReception {

    private final Map<BinairePhotoVue, byte[]> binaires = new HashMap<>();

    @Override
    public void deposer(BinairePhotoVue photo, byte[] octets) {
        binaires.put(photo, Arrays.copyOf(octets, octets.length));
    }

    @Override
    public Optional<byte[]> lire(BinairePhotoVue photo) {
        return Optional.ofNullable(binaires.get(photo)).map(octets -> Arrays.copyOf(octets, octets.length));
    }

    @Override
    public void retirer(BinairePhotoVue photo) {
        binaires.remove(photo);
    }

    @Override
    public void retirerTout(LocataireId locataire) {
        binaires.keySet().removeIf(photo -> photo.locataire().equals(locataire.valeur()));
    }
}
