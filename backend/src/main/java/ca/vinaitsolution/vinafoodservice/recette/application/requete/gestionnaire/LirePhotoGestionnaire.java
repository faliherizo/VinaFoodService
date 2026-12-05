package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.recette.application.port.PhotosLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LirePhotoRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ContenuPhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PhotoIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

import java.util.Optional;

/**
 * Binaire d'une photographie : la ligne doit exister dans la recette du tenant, puis le binaire dans le stockage. Une ligne sans
 * binaire (stockage perdu) rend 404 comme une photographie inconnue.
 */
public class LirePhotoGestionnaire {

    private final PhotosLecture lecture;
    private final StockagePhotos stockage;
    private final PorteeRecette portee;

    public LirePhotoGestionnaire(PhotosLecture lecture, StockagePhotos stockage, PorteeRecette portee) {
        this.lecture = lecture;
        this.stockage = stockage;
        this.portee = portee;
    }

    public Optional<ContenuPhotoVue> traiter(LirePhotoRequete requete) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            throw new RecetteHorsPortee();
        }
        PhotoVue photo = lecture.photo(requete.locataire(), requete.photo()).orElseThrow(PhotoIntrouvable::new);
        return stockage.lire(requete.locataire(), requete.photo()).map(octets -> new ContenuPhotoVue(photo.typeMedia(), octets));
    }
}
