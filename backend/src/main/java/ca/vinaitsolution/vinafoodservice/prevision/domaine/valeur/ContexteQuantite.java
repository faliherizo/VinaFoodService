package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * Ce qu'une stratégie connaît d'un mets à recommander (VF-18) : la fréquentation prévue du repas, la part du mets, la consommation
 * observée du repas, les surplus du mets et le minimum d'observations du tenant.
 *
 * <p>Calcul commun aux stratégies (ADR 0138) : présences prévues × part du mets × portions par convive, moins les surplus à
 * déduire, arrondi en portions entières (demi vers le haut). Chaque étape est arrondie pour que les effets publiés s'additionnent
 * exactement en la quantité affichée (ADR 0104) ; l'intervalle suit les bornes des présences et de la part.
 */
public record ContexteQuantite(Frequentation frequentation, PartMets part, ConsommationObservee consommation, SurplusMets surplus,
                               MinimumQuantites minimum) {

    private static final int DECIMALES_CONSOMMATION = 2;

    public ContexteQuantite {
        Objects.requireNonNull(frequentation, "frequentation");
        Objects.requireNonNull(part, "part");
        Objects.requireNonNull(consommation, "consommation");
        Objects.requireNonNull(surplus, "surplus");
        Objects.requireNonNull(minimum, "minimum");
    }

    /** La quantité recommandée par la stratégie, selon la consommation qu'elle retient. */
    public QuantiteRecommandee quantite(CodeStrategieQuantites strategie, ConsommationRetenue retenue) {
        BigDecimal presences = BigDecimal.valueOf(frequentation.valeur());
        BigDecimal parConvive = retenue.parConvive().orElse(BigDecimal.ONE);
        BigDecimal fraction = PartMets.fraction(part.pourcentage());
        BigDecimal brut = presences.multiply(fraction).multiply(parConvive);
        BigDecimal deduit = surplus.aDeduire() ? surplus.portions().min(brut) : BigDecimal.ZERO;
        int populaires = arrondi(presences.multiply(fraction));
        int consommees = arrondi(brut);
        int portions = arrondi(brut.subtract(deduit));
        List<FacteurQuantite> facteurs = List.of(
                new FacteurQuantite(SourceQuantite.FREQUENTATION, true, presences, frequentation.valeur(), 0),
                new FacteurQuantite(SourceQuantite.POPULARITE, part.origine() == OriginePart.POPULARITE, part.pourcentage(),
                        populaires - frequentation.valeur(), 0),
                new FacteurQuantite(SourceQuantite.CONSOMMATION, retenue.parConvive().isPresent(),
                        parConvive.setScale(DECIMALES_CONSOMMATION, RoundingMode.HALF_UP), consommees - populaires,
                        consommation.observations()),
                new FacteurQuantite(SourceQuantite.SURPLUS, deduit.signum() > 0, surplus.portions(), portions - consommees, 0));
        boolean repli = retenue.repli() || part.origine() == OriginePart.PARTS_EGALES;
        return new QuantiteRecommandee(portions, intervalle(parConvive, deduit, portions), strategie, repli, facteurs);
    }

    private Intervalle intervalle(BigDecimal parConvive, BigDecimal deduit, int portions) {
        Intervalle presences = frequentation.intervalle();
        int bas = borne(presences.minimum(), part.minimum(), parConvive, deduit);
        int haut = borne(presences.maximum(), part.maximum(), parConvive, deduit);
        return new Intervalle(Math.min(bas, portions), Math.max(haut, portions));
    }

    private static int borne(int presences, BigDecimal pourcentage, BigDecimal parConvive, BigDecimal deduit) {
        BigDecimal valeur = BigDecimal.valueOf(presences).multiply(PartMets.fraction(pourcentage)).multiply(parConvive).subtract(deduit);
        return arrondi(valeur.max(BigDecimal.ZERO));
    }

    private static int arrondi(BigDecimal valeur) {
        return valeur.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }
}
