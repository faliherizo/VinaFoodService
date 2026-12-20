package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Catégorie budgétaire, forfaits par personne de chaque type de service et version des paramètres d'imputation (ADR 0176). */
public record ImputationTraiteurVue(String categorie, List<Forfait> forfaits, long version) {

    /** Forfait par personne d'un type de service. */
    public record Forfait(UUID typeTraiteurId, BigDecimal montantParPersonne) {

        public Forfait {
            Objects.requireNonNull(typeTraiteurId, "typeTraiteurId");
            Objects.requireNonNull(montantParPersonne, "montantParPersonne");
        }
    }

    public ImputationTraiteurVue {
        Objects.requireNonNull(categorie, "categorie");
        forfaits = List.copyOf(forfaits);
    }
}
