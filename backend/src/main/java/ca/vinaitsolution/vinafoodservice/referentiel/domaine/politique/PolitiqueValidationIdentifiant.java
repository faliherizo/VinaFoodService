package ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique;

import java.util.Optional;

/**
 * Stratégie de validation d'une valeur d'identifiant, choisie par le tenant via son code (ADR 0005). En ajouter une = ajouter
 * une classe et l'enregistrer dans {@link PolitiquesValidationIdentifiant} ; aucun code n'est fourni par l'administrateur.
 */
public interface PolitiqueValidationIdentifiant {

    String code();

    boolean accepteParametre(Optional<String> parametre);

    boolean estValide(String valeurNormalisee, Optional<String> parametre);
}
