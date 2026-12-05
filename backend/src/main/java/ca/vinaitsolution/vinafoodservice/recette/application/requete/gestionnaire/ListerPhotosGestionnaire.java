package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PhotosLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.ListerPhotosRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

import java.util.List;

/** Photographies d'une recette par rang : au plus 10 (album borné), 404 pour une recette inconnue du tenant. */
public class ListerPhotosGestionnaire {

    private final PhotosLecture lecture;
    private final PorteeRecette portee;

    public ListerPhotosGestionnaire(PhotosLecture lecture, PorteeRecette portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<PhotoVue> traiter(ListerPhotosRequete requete) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            throw new RecetteHorsPortee();
        }
        return lecture.photos(requete.locataire(), requete.recette()).orElseThrow(RecetteIntrouvable::new);
    }
}
