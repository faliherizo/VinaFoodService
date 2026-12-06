package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Faire varier les présences prévues de chaque repas de la période : en pourcentage ({@value #POURCENTAGE_MIN} à
 * {@value #POURCENTAGE_MAX} %) ou d'un nombre de personnes ({@value #ABSOLU_MIN} à {@value #ABSOLU_MAX}) ; pour tout le site, ou
 * pour un contingent — le pourcentage porte alors sur son effectif du jour, et le nombre ne vaut que les jours où il est présent.
 */
public record VariationPresences(ModeVariation mode, BigDecimal valeur, Optional<UUID> contingent) implements Variation {

    public static final String NATURE = "presences";
    public static final int POURCENTAGE_MIN = -100;
    public static final int POURCENTAGE_MAX = 300;
    public static final int ABSOLU_MIN = -5_000;
    public static final int ABSOLU_MAX = 5_000;
    public static final String HORS_BORNES = "menu.simulation.presences-hors-bornes";
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public VariationPresences {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(contingent, "contingent");
        boolean pourcentage = mode == ModeVariation.POURCENTAGE;
        int minimum = pourcentage ? POURCENTAGE_MIN : ABSOLU_MIN;
        int maximum = pourcentage ? POURCENTAGE_MAX : ABSOLU_MAX;
        boolean entier = valeur.stripTrailingZeros().scale() <= 0;
        if (valeur.compareTo(BigDecimal.valueOf(minimum)) < 0 || valeur.compareTo(BigDecimal.valueOf(maximum)) > 0
                || !pourcentage && !entier) {
            throw ValidationEchouee.surLeChamp("valeur", HORS_BORNES);
        }
    }

    @Override
    public String nature() {
        return NATURE;
    }

    /** Présences d'un repas après la variation, sachant les effectifs des contingents présents ce jour-là. */
    public BigDecimal appliquer(BigDecimal presences, Map<UUID, Integer> effectifs) {
        if (contingent.isEmpty()) {
            return mode == ModeVariation.ABSOLU ? presences.add(valeur)
                    : presences.multiply(BigDecimal.ONE.add(valeur.divide(CENT, MathContext.DECIMAL128)));
        }
        int effectif = effectifs.getOrDefault(contingent.get(), 0);
        if (effectif <= 0) {
            return presences;
        }
        return mode == ModeVariation.ABSOLU ? presences.add(valeur)
                : presences.add(BigDecimal.valueOf(effectif).multiply(valeur).divide(CENT, MathContext.DECIMAL128));
    }
}
