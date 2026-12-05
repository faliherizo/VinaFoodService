package ca.vinaitsolution.vinafoodservice.recette.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PhotoIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PlafondPhotosAtteint;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TexteRemplacement;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Album des photographies d'une recette (EF-07) : au plus {@value #MAXIMUM}, dans l'ordre de leur rang. Une photographie ajoutée
 * prend le rang qui suit le dernier ; un retrait ne renumérote pas les autres. Deux ajouts concurrents visent le même rang, et
 * l'unicité du rang refuse le second (ADR 0117) : l'album n'a pas besoin de verrou.
 */
public record AlbumPhotos(LocataireId locataire, RecetteId recette, List<PhotoRecette> photos) {

    public static final int MAXIMUM = 10;

    public AlbumPhotos {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(recette, "recette");
        photos = photos.stream().sorted(Comparator.comparingInt(photo -> photo.rang().valeur())).toList();
    }

    /** @throws PlafondPhotosAtteint si l'album est plein */
    public void exigerPlace() {
        if (photos.size() >= MAXIMUM) {
            throw new PlafondPhotosAtteint();
        }
    }

    /**
     * Nouvelle photographie, au rang qui suit le dernier.
     *
     * @throws PlafondPhotosAtteint si l'album est plein
     */
    public PhotoRecette ajouter(PhotoId id, TexteRemplacement texte, ImageNormalisee image, Revision revision) {
        exigerPlace();
        PhotoRecette.Rang rang = photos.isEmpty() ? new PhotoRecette.Rang(1) : photos.getLast().rang().suivant();
        return new PhotoRecette(locataire, id, recette, rang, texte,
                new PhotoRecette.Image(image.format(), image.dimensions(), image.taille()), revision);
    }

    /** @throws PhotoIntrouvable si la photographie n'est pas dans l'album */
    public PhotoRecette photo(PhotoId id) {
        return photos.stream().filter(photo -> photo.id().equals(id)).findFirst().orElseThrow(PhotoIntrouvable::new);
    }
}
