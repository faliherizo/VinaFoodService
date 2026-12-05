package ca.vinaitsolution.vinafoodservice.recette.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;

import java.util.Objects;
import java.util.Optional;

/**
 * Une version, mise à l'échelle pour {@code portions} (par défaut ses portions de base), avec les composantes substituables
 * choisies (EF-02 ; aucune : la recette telle que prévue).
 */
public record LireVersionRequete(LocataireId locataire, RecetteId recette, int numero, Optional<Integer> portions,
                                 Substitutions substitutions) {

    public LireVersionRequete {
        Objects.requireNonNull(substitutions, "substitutions");
    }

    /** Version telle que prévue, sans substitution. */
    public LireVersionRequete(LocataireId locataire, RecetteId recette, int numero, Optional<Integer> portions) {
        this(locataire, recette, numero, portions, Substitutions.AUCUNE);
    }
}
