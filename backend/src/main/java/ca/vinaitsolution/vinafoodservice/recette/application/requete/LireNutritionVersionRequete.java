package ca.vinaitsolution.vinafoodservice.recette.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;

import java.util.Objects;

/** Valeur nutritive par portion d'une version, avec les composantes substituables choisies (EF-02 ; aucune : telle que prévue). */
public record LireNutritionVersionRequete(LocataireId locataire, RecetteId recette, int numero, Substitutions substitutions) {

    public LireNutritionVersionRequete {
        Objects.requireNonNull(substitutions, "substitutions");
    }
}
