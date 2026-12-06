package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/** Écart d'un compte au théorique : compté − théorique, et son pourcentage du théorique (absent pour un théorique nul). */
public record Ecart(BigDecimal compte, BigDecimal theorique) {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public Ecart {
        Objects.requireNonNull(compte, "compte");
        Objects.requireNonNull(theorique, "theorique");
    }

    public BigDecimal quantite() {
        return compte.subtract(theorique);
    }

    /** Écart en % de la valeur absolue du théorique, à une décimale ; vide si le théorique est nul. */
    public Optional<BigDecimal> pourcentage() {
        if (theorique.signum() == 0) {
            return Optional.empty();
        }
        return Optional.of(quantite().multiply(CENT).divide(theorique.abs(), 1, RoundingMode.HALF_UP));
    }

    /** Au-delà du seuil ; sur un théorique nul, tout compte non nul l'est. */
    public boolean estHorsSeuil(SeuilEcart seuil) {
        return pourcentage().map(pourcentage -> pourcentage.abs().compareTo(BigDecimal.valueOf(seuil.pourcentage())) > 0)
                .orElse(compte.signum() != 0);
    }
}
