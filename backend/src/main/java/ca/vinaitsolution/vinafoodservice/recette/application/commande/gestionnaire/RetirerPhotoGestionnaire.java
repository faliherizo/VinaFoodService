package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.RetirerPhotoCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ApresValidation;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.AlbumPhotosRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

/**
 * Retire une photographie : la ligne, puis le binaire une fois la transaction validée (journal de configuration compris). Une
 * annulation garde la ligne et son binaire ; une panne du stockage après validation laisse un binaire que plus rien ne nomme,
 * jamais une ligne sans binaire (ADR 0117).
 */
public class RetirerPhotoGestionnaire extends EditionRecetteGestionnaire {

    private final AlbumPhotosRepository albums;
    private final StockagePhotos stockage;
    private final ApresValidation apresValidation;

    public RetirerPhotoGestionnaire(Services services, AlbumPhotosRepository albums, StockagePhotos stockage,
                                    ApresValidation apresValidation) {
        super(services);
        this.albums = albums;
        this.stockage = stockage;
        this.apresValidation = apresValidation;
    }

    @ModificationConfiguration(domaine = "recette.photo.retirer", objet = "photo")
    public void traiter(RetirerPhotoCommande commande) {
        exigerPortee(PermissionRecette.ECRIRE);
        PhotoRecette photo = albums.album(commande.locataire(), commande.recette()).photo(commande.photo());
        albums.retirer(photo);
        apresValidation.executer(() -> stockage.retirer(commande.locataire(), commande.reference()));
    }
}
