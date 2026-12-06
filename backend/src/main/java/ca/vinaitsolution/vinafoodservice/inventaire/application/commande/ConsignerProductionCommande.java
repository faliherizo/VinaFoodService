package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Portions d'une recette produites à un site (VF-13, ADR 0131), et celles déclarées auparavant pour la même production : seule la
 * différence sort (ou rentre) de l'inventaire.
 */
public record ConsignerProductionCommande(LocataireId locataire, SiteId site, Produite produite, UUID production) {

    /** Recette, portions produites et portions précédemment déclarées. */
    public record Produite(RecetteId recette, BigDecimal portions, Optional<BigDecimal> precedentes) {

        public Produite {
            Objects.requireNonNull(recette, "recette");
            Objects.requireNonNull(portions, "portions");
            Objects.requireNonNull(precedentes, "precedentes");
        }
    }
}
