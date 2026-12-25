package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Place d'un cycle dans la suite de ses versions (VF-90, EF-27 ; ADR 0205) : son numéro (1 pour un cycle créé, puis 2, 3…) et, pour
 * une nouvelle version, la version approuvée dont elle reprend la composition, avec qui l'a créée et quand. La version précédente
 * reste consultable.
 */
public record Lignee(int numero, Optional<Derivation> derivation) {

    /** Lignée d'un cycle créé : première version, sans précédente. */
    public static final Lignee PREMIERE = new Lignee(1, Optional.empty());

    /** Version précédente et acte de création de la nouvelle version. */
    public record Derivation(CycleId precedente, Acte acte) {

        public Derivation {
            Objects.requireNonNull(precedente, "precedente");
            Objects.requireNonNull(acte, "acte");
        }
    }

    public Lignee {
        if (numero < 1) {
            throw new IllegalArgumentException("numero");
        }
        Objects.requireNonNull(derivation, "derivation");
    }

    /** Lignée de la version qui suit celle-ci, dérivée de ce cycle par cet acte. */
    public Lignee suivante(CycleId cycle, Acte acte) {
        return new Lignee(numero + 1, Optional.of(new Derivation(cycle, acte)));
    }

    /** Version précédente ; aucune pour une première version. */
    public Optional<CycleId> precedente() {
        return derivation.map(Derivation::precedente);
    }
}
