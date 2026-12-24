package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Objects;
import java.util.Optional;

/**
 * Coût d'un mets servi en variante (VF-89) : son coût par portion si la version active la prévoit, sinon pourquoi il manque (jamais
 * compté à 0 $).
 */
public record CoutVarianteVue(Etat etat, Optional<CoutMetsVue> cout) {

    /** La variante s'applique à la version active, ou pourquoi elle ne s'applique pas. */
    public enum Etat {
        APPLICABLE,
        NON_PREVUE,
        SANS_VERSION_ACTIVE
    }

    public CoutVarianteVue {
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(cout, "cout");
    }
}
