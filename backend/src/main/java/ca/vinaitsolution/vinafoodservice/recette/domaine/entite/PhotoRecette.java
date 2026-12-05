package ca.vinaitsolution.vinafoodservice.recette.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TexteRemplacement;

import java.util.Objects;

/**
 * Photographie d'une recette (EF-07, ADR 0117) : son rang dans l'album, son texte de remplacement et ce que l'on sait de l'image
 * réencodée (format, dimensions, taille). Le binaire est hors de l'entité, dans le stockage. Seul le texte se modifie, sur la
 * version lue (ADR 0040).
 */
public record PhotoRecette(LocataireId locataire, PhotoId id, RecetteId recette, Rang rang, TexteRemplacement texte, Image image,
                           Revision revision) {

    /** Place de la photographie dans l'album : 1 pour la première ajoutée. */
    public record Rang(int valeur) {

        public Rang {
            if (valeur < 1) {
                throw new IllegalArgumentException("le rang d'une photographie commence à 1");
            }
        }

        public Rang suivant() {
            return new Rang(valeur + 1);
        }
    }

    /** Image réencodée : format, dimensions et taille en octets. */
    public record Image(FormatImage format, DimensionsImage dimensions, int octets) {

        public Image {
            Objects.requireNonNull(format, "format");
            Objects.requireNonNull(dimensions, "dimensions");
            if (octets < 1) {
                throw new IllegalArgumentException("une image a au moins un octet");
            }
        }
    }

    public PhotoRecette {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(rang, "rang");
        Objects.requireNonNull(texte, "texte");
        Objects.requireNonNull(image, "image");
        Objects.requireNonNull(revision, "revision");
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    public PhotoRecette modifierTexte(TexteRemplacement nouveau, Modification modification) {
        return new PhotoRecette(locataire, id, recette, rang, nouveau, image, revision.succeder(modification));
    }
}
