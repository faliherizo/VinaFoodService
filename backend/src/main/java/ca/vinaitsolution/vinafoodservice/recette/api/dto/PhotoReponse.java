package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.UUID;

/** Photographie d'une recette : rang, texte de remplacement, type et dimensions de l'image réencodée, taille, version (ETag). */
public record PhotoReponse(UUID id, int rang, String texteRemplacement, String typeMedia, int largeur, int hauteur, int octets,
                           long version) {
}
