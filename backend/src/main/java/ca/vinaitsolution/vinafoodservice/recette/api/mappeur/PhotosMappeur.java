package ca.vinaitsolution.vinafoodservice.recette.api.mappeur;

import ca.vinaitsolution.vinafoodservice.recette.api.dto.PhotoReponse;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;

/** Vue d'une photographie → réponse de l'API. */
public final class PhotosMappeur {

    private PhotosMappeur() {
    }

    public static PhotoReponse reponse(PhotoVue vue) {
        return new PhotoReponse(vue.id(), vue.rang(), vue.texteRemplacement(), vue.typeMedia(), vue.dimensions().largeur(),
                vue.dimensions().hauteur(), vue.octets(), vue.version());
    }
}
