package ca.vinaitsolution.vinafoodservice.catalogue.application.critere;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Filtres combinables de la liste des denrées (EF-29) : texte cherché dans le nom, le code produit et les codes des fournisseurs
 * (sans tenir compte de la casse), catégorie, allergène (présent ou en traces), et les denrées retirées ou non.
 */
public record CriteresDenrees(Optional<String> recherche, Optional<UUID> categorie, Optional<UUID> allergene, boolean inclureRetirees) {

    public CriteresDenrees {
        Objects.requireNonNull(recherche, "recherche");
        Objects.requireNonNull(categorie, "categorie");
        Objects.requireNonNull(allergene, "allergene");
    }
}
