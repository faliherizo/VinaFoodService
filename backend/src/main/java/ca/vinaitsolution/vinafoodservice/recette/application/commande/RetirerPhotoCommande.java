package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;

/** Retrait d'une photographie : la ligne, puis le binaire. */
public record RetirerPhotoCommande(LocataireId locataire, RecetteId recette, PhotoId photo, Acteur auteur) {

    public ReferencePhoto reference() {
        return new ReferencePhoto(recette, photo);
    }
}
