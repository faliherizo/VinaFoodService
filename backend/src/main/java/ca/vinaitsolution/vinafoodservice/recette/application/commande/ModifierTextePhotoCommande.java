package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;

import java.util.Optional;

/** Nouveau texte de remplacement d'une photographie, sur la version lue (ADR 0040). */
public record ModifierTextePhotoCommande(LocataireId locataire, RecetteId recette, PhotoId photo, Optional<String> texteRemplacement,
                                         VersionAgregat versionLue, Acteur auteur) {

    public ReferencePhoto reference() {
        return new ReferencePhoto(recette, photo);
    }
}
