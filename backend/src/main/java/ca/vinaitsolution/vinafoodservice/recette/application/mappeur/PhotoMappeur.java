package ca.vinaitsolution.vinafoodservice.recette.application.mappeur;

import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;

/** Photographie du domaine → vue rendue par les commandes. */
public final class PhotoMappeur {

    private PhotoMappeur() {
    }

    public static PhotoVue vue(PhotoRecette photo) {
        return new PhotoVue(photo.id().valeur(), photo.rang().valeur(), photo.texte().valeur(), photo.image().format().typeMedia(),
                new PhotoVue.Dimensions(photo.image().dimensions().largeur(), photo.image().dimensions().hauteur()),
                photo.image().octets(), photo.revision().version().numero());
    }
}
