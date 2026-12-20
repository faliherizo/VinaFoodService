package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Coût de revient d'un service servi et son imputation (ADR 0176) : référence, catégorie et instant ; montants absents pour qui ne
 * lit pas les coûts du site.
 */
public record CoutServiceVue(String reference, String categorie, Instant etabliLe, Optional<Montants> montants) {

    /** Valeur des sorties d'inventaire, forfait par personne, personnes servies et coût de revient. */
    public record Montants(BigDecimal valeurSorties, BigDecimal forfaitParPersonne, int personnes, BigDecimal montant) {

        public Montants {
            Objects.requireNonNull(valeurSorties, "valeurSorties");
            Objects.requireNonNull(forfaitParPersonne, "forfaitParPersonne");
            Objects.requireNonNull(montant, "montant");
        }
    }

    public CoutServiceVue {
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(categorie, "categorie");
        Objects.requireNonNull(etabliLe, "etabliLe");
        Objects.requireNonNull(montants, "montants");
    }

    /** Même coût, montants masqués. */
    public CoutServiceVue sansMontants() {
        return new CoutServiceVue(reference, categorie, etabliLe, Optional.empty());
    }
}
