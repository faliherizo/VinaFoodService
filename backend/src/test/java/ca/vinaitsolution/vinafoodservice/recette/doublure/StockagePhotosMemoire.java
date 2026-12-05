package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Binaires en mémoire, nommés par (tenant, recette, photographie). */
public class StockagePhotosMemoire implements StockagePhotos {

    private final Map<Cle, byte[]> binaires = new HashMap<>();

    private record Cle(LocataireId locataire, ReferencePhoto photo) {
    }

    @Override
    public void deposer(LocataireId locataire, ReferencePhoto photo, ImageNormalisee image) {
        binaires.put(new Cle(locataire, photo), image.octets());
    }

    @Override
    public Optional<byte[]> lire(LocataireId locataire, ReferencePhoto photo) {
        return Optional.ofNullable(binaires.get(new Cle(locataire, photo))).map(byte[]::clone);
    }

    @Override
    public void retirer(LocataireId locataire, ReferencePhoto photo) {
        binaires.remove(new Cle(locataire, photo));
    }

    @Override
    public void retirerTout(LocataireId locataire) {
        binaires.keySet().removeIf(cle -> cle.locataire().equals(locataire));
    }

    /** Nombre de binaires déposés, tous tenants confondus. */
    public int nombre() {
        return binaires.size();
    }
}
