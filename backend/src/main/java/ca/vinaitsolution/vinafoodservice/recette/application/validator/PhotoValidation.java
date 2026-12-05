package ca.vinaitsolution.vinafoodservice.recette.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuDepose;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TexteRemplacement;

import java.util.Optional;

/** Admission d'un dépôt de photographie : texte et fichier jugés ensemble, toutes les erreurs rendues à la fois (400). */
public class PhotoValidation {

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur chaque champ refusé */
    public PhotoValidee valider(Optional<String> texte, byte[] octets) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<TexteRemplacement> remplacement = erreurs.champ(() -> new TexteRemplacement(texte.orElse(null)));
        Optional<FormatImage> format = erreurs.champ(() -> ContenuDepose.admettre(octets));
        erreurs.verifier();
        return new PhotoValidee(remplacement.orElseThrow(), format.orElseThrow());
    }
}
