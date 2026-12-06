package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Un constat expliqué de la comparaison (ADR 0104) : son type, la ligne commandée et la ligne annoncée qui le fondent (l'une ou
 * l'autre absente selon le type), d'où se lisent les quantités et l'écart.
 */
public record Ecart(TypeEcart type, Optional<LigneCommandee> commandee, Optional<LigneAvis> annoncee) {

    public Ecart {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(commandee, "commandee");
        Objects.requireNonNull(annoncee, "annoncee");
    }

    /** Quantité annoncée moins quantité commandée ; une absence compte pour zéro. */
    public BigDecimal difference() {
        return annoncee.map(LigneAvis::quantite).orElse(BigDecimal.ZERO)
                .subtract(commandee.map(LigneCommandee::quantite).orElse(BigDecimal.ZERO));
    }
}
