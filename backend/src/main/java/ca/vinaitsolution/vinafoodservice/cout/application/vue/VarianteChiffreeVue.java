package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.util.Objects;
import java.util.Optional;

/** Variante servie lue puis chiffrée (VF-89) : son coût si elle s'applique à la version active, sinon aucun (jamais 0 $). */
public record VarianteChiffreeVue(VarianteServieLueVue lue, Optional<CoutRecetteVue> cout) {

    public VarianteChiffreeVue {
        Objects.requireNonNull(lue, "lue");
        Objects.requireNonNull(cout, "cout");
    }
}
