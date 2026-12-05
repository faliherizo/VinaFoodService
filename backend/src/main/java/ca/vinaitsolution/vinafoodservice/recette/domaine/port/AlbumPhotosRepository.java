package ca.vinaitsolution.vinafoodservice.recette.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.AlbumPhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

/** Photographies des recettes du tenant (ADR 0117) : métadonnées seulement, le binaire est confié à {@code StockagePhotos}. */
public interface AlbumPhotosRepository {

    /** Album de la recette, vide si elle n'a aucune photographie (l'existence de la recette se vérifie ailleurs). */
    AlbumPhotos album(LocataireId locataire, RecetteId recette);

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre photographie a pris ce
     *         rang entre la lecture de l'album et l'ajout
     */
    void ajouter(PhotoRecette photo);

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    void mettreAJour(PhotoRecette photo, VersionAgregat versionLue);

    /** Retire la photographie ; sans effet si elle n'existe plus. */
    void retirer(PhotoRecette photo);
}
