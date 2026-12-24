package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Écart de prix d'une substitution par une autre denrée et ses facteurs (VF-91 ; ADR 0104, 0203) : prix convenu de l'article commandé
 * et prix effectif du substitut par unité de commande, leur écart, le facteur de conditionnement de chacun et le prix par unité
 * principale qui en découle (6 décimales, comme le coût d'entrée).
 */
public record EcartSubstitution(BigDecimal prixCommande, BigDecimal prixSubstitut, BigDecimal ecartPrix, BigDecimal facteurCommande,
                                BigDecimal facteurSubstitut, BigDecimal prixUnitaireCommande, BigDecimal prixUnitaireSubstitut) {

    public EcartSubstitution {
        Objects.requireNonNull(prixCommande, "prixCommande");
        Objects.requireNonNull(prixSubstitut, "prixSubstitut");
        Objects.requireNonNull(ecartPrix, "ecartPrix");
        Objects.requireNonNull(facteurCommande, "facteurCommande");
        Objects.requireNonNull(facteurSubstitut, "facteurSubstitut");
        Objects.requireNonNull(prixUnitaireCommande, "prixUnitaireCommande");
        Objects.requireNonNull(prixUnitaireSubstitut, "prixUnitaireSubstitut");
    }

    /** Écart entre le prix convenu commandé (et son facteur) et le prix effectif du substitut (et le sien). */
    public static EcartSubstitution entre(BigDecimal prixCommande, BigDecimal facteurCommande, BigDecimal prixSubstitut,
                                          BigDecimal facteurSubstitut) {
        return new EcartSubstitution(prixCommande, prixSubstitut, prixSubstitut.subtract(prixCommande), facteurCommande,
                facteurSubstitut, unitaire(prixCommande, facteurCommande), unitaire(prixSubstitut, facteurSubstitut));
    }

    private static BigDecimal unitaire(BigDecimal prix, BigDecimal facteur) {
        return prix.divide(facteur, ArticleAttendu.DECIMALES_COUT, RoundingMode.HALF_UP);
    }
}
