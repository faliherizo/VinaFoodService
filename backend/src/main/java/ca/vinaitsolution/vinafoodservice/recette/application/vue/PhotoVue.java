package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.UUID;

/** Photographie d'une recette telle que lue : rang, texte de remplacement, type, dimensions, taille et version (ETag). */
public record PhotoVue(UUID id, int rang, String texteRemplacement, String typeMedia, Dimensions dimensions, int octets,
                       long version) {

    /** Largeur et hauteur en pixels de l'image réencodée. */
    public record Dimensions(int largeur, int hauteur) {
    }
}
