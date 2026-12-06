package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/** Coût d'une portion d'un mets (au cent) ; partiel, c'est un minimum : un prix manque (ADR 0116). */
public record CoutUnitaire(BigDecimal montant, boolean estPartiel) {

    public CoutUnitaire {
        Objects.requireNonNull(montant, "montant");
        if (montant.signum() < 0) {
            throw new IllegalArgumentException("Un coût par portion n'est jamais négatif");
        }
    }
}
