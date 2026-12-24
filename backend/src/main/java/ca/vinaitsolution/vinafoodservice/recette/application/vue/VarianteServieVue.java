package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesServies;

import java.util.Objects;
import java.util.Optional;

/**
 * Variante servie relue sur la version active (VF-89) : la demande, son état et, si elle s'applique, la composition effective
 * (numéro de la version active, portions de base, ingrédients effectifs).
 */
public record VarianteServieVue(VariantesServies.Demande demande, Etat etat, Optional<CompositionRecetteVue> composition) {

    /** La variante s'applique, ou pourquoi elle ne s'applique pas. */
    public enum Etat {
        APPLICABLE,
        /** Un rang ou une denrée que la version active ne déclare pas (la version a changé depuis le choix). */
        NON_PREVUE,
        SANS_VERSION_ACTIVE
    }

    public VarianteServieVue {
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(composition, "composition");
        if ((etat == Etat.APPLICABLE) != composition.isPresent()) {
            throw new IllegalArgumentException("Composition présente si et seulement si la variante s'applique");
        }
    }
}
