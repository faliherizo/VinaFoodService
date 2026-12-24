package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;

import java.util.Objects;
import java.util.Optional;

/**
 * Variante servie lue du bottin (VF-89) : la demande, son état et, si elle s'applique à la version active, sa composition effective.
 */
public record VarianteServieLueVue(CompositionsCout.VarianteServie variante, Etat etat, Optional<CompositionVue> composition) {

    /** La variante s'applique à la version active, ou pourquoi elle ne s'applique pas. */
    public enum Etat {
        APPLICABLE,
        NON_PREVUE,
        SANS_VERSION_ACTIVE
    }

    public VarianteServieLueVue {
        Objects.requireNonNull(variante, "variante");
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(composition, "composition");
        if ((etat == Etat.APPLICABLE) != composition.isPresent()) {
            throw new IllegalArgumentException("Composition présente si et seulement si la variante s'applique");
        }
    }
}
