package ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique;

import java.util.Optional;

/** {@code AUCUNE} : toute valeur normalisée non vide est acceptée (identifiants sources au format inconnu). */
public final class PolitiqueSansValidation implements PolitiqueValidationIdentifiant {

    public static final String CODE = "AUCUNE";

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public boolean accepteParametre(Optional<String> parametre) {
        return parametre.isEmpty();
    }

    @Override
    public boolean estValide(String valeurNormalisee, Optional<String> parametre) {
        return true;
    }
}
