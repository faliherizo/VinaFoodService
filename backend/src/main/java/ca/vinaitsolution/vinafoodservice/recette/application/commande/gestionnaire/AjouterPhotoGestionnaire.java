package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.AjouterPhotoCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.mappeur.PhotoMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.application.port.TraitementImage;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.PhotoValidation;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.PhotoValidee;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.AlbumPhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.AlbumPhotosRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;

/**
 * Ajoute une photographie à une recette (EF-07, ADR 0117) : portée et recette vérifiées, dépôt admis (texte, taille, format lu dans
 * les octets), place dans l'album, image normalisée, binaire déposé puis ligne insérée ; si l'insertion échoue (rang pris par un
 * ajout concurrent), le binaire est retiré.
 */
public class AjouterPhotoGestionnaire extends EditionRecetteGestionnaire {

    /** Album, stockage du binaire, traitement d'image et générateur d'identifiants. */
    public record Photos(AlbumPhotosRepository albums, StockagePhotos stockage, TraitementImage traitement,
                         GenerateurIdentifiant generateur) {
    }

    private final Photos photos;
    private final PhotoValidation validation;

    public AjouterPhotoGestionnaire(Services services, Photos photos, PhotoValidation validation) {
        super(services);
        this.photos = photos;
        this.validation = validation;
    }

    @ModificationConfiguration(domaine = "recette.photo.ajouter", objet = "recette")
    public PhotoVue traiter(AjouterPhotoCommande commande) {
        charger(PermissionRecette.ECRIRE, commande.locataire(), commande.recette());
        byte[] octets = commande.octets();
        PhotoValidee admise = validation.valider(commande.texteRemplacement(), octets);
        AlbumPhotos album = photos.albums().album(commande.locataire(), commande.recette());
        album.exigerPlace();
        ImageNormalisee image = photos.traitement().normaliser(octets, admise.format());
        PhotoRecette photo = album.ajouter(new PhotoId(photos.generateur().nouveau()), admise.texte(), image,
                Revision.initiale(commande.auteur(), services().horloge().maintenant()));
        deposerPuisInserer(photo, image);
        return PhotoMappeur.vue(photo);
    }

    private void deposerPuisInserer(PhotoRecette photo, ImageNormalisee image) {
        ReferencePhoto reference = new ReferencePhoto(photo.recette(), photo.id());
        photos.stockage().deposer(photo.locataire(), reference, image);
        try {
            photos.albums().ajouter(photo);
        } catch (RuntimeException refus) {
            photos.stockage().retirer(photo.locataire(), reference);
            throw refus;
        }
    }
}
