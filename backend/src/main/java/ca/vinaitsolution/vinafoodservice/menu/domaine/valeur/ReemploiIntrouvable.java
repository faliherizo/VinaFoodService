package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Surplus pour lequel aucun repas de l'horizon n'admet de réemploi (EF-48) : la suite conseillée est de le congeler avant sa date
 * limite (VF-12), expliquée par ses facteurs.
 */
public record ReemploiIntrouvable(UUID surplus, RecetteId recette, BigDecimal portions, LocalDate congelerAvant, List<Facteur> facteurs) {

    public ReemploiIntrouvable {
        Objects.requireNonNull(surplus, "surplus");
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(portions, "portions");
        Objects.requireNonNull(congelerAvant, "congelerAvant");
        facteurs = List.copyOf(facteurs);
    }
}
