package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Portions planifiées, produites et servies d'un mets (VF-13). Le servi suppose le produit et ne le dépasse pas. L'écart
 * planifié / produit, en pourcentage du planifié, se motive au-delà du seuil du tenant (EF-27, EF-63).
 */
public record QuantitesProduction(Quantite planifiee, Optional<Quantite> produite, Optional<Quantite> servie) {

    static final String SERVIE_SANS_PRODUITE = "production.production.servie-sans-produite";
    static final String SERVIE_SUPERIEURE = "production.production.servie-superieure";
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public QuantitesProduction {
        Objects.requireNonNull(planifiee, "planifiee");
        Objects.requireNonNull(produite, "produite");
        Objects.requireNonNull(servie, "servie");
        if (servie.isPresent() && produite.isEmpty()) {
            throw ValidationEchouee.surLeChamp("servie", SERVIE_SANS_PRODUITE);
        }
        if (servie.isPresent() && servie.get().depasse(produite.get())) {
            throw ValidationEchouee.surLeChamp("servie", SERVIE_SUPERIEURE);
        }
    }

    public EtatProduction etat() {
        if (servie.isPresent()) {
            return EtatProduction.SERVI;
        }
        return produite.isPresent() ? EtatProduction.PRODUIT : EtatProduction.PREVU;
    }

    /** |produit − planifié| / planifié × 100, au dixième (demi vers le haut) ; vide sans produit ou sur un planifié nul. */
    public Optional<BigDecimal> ecartPourcentage() {
        if (produite.isEmpty() || planifiee.estNulle()) {
            return Optional.empty();
        }
        BigDecimal ecart = produite.get().valeur().subtract(planifiee.valeur()).abs();
        return Optional.of(ecart.multiply(CENT).divide(planifiee.valeur(), 1, RoundingMode.HALF_UP));
    }

    /** Vrai si l'écart dépasse le seuil, ou si un mets non planifié a été produit. */
    public boolean exigeMotif(SeuilEcart seuil) {
        if (produite.isEmpty()) {
            return false;
        }
        if (planifiee.estNulle()) {
            return !produite.get().estNulle();
        }
        return ecartPourcentage().orElseThrow().compareTo(BigDecimal.valueOf(seuil.pourcentage())) > 0;
    }
}
