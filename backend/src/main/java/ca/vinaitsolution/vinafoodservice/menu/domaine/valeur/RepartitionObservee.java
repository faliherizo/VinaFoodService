package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Répartition des présences d'un repas entre ses choix (VF-42, ADR 0170, amende 0151) : quand la popularité observée du repas est
 * estimée, la part d'un mets est la part prévue de son type de plat partagée également entre les mets de ce type au repas — la règle
 * de la part du mets des quantités recommandées (VF-18, ADR 0138) —, ramenée à un tout ; sinon des parts égales entre les choix
 * (repli). Les parts prévues sont des fractions (0 à 1) par type de plat, connues pour chaque configuration estimée.
 */
public record RepartitionObservee(Map<RecetteId, TypePlatId> types, Map<TypesOffertsAuRepas, Map<TypePlatId, BigDecimal>> parts) {

    /** Les parts de base d'un repas et si la popularité observée les a données. */
    public record Base(Map<RecetteId, BigDecimal> parts, boolean parPopularite) {

        public Base {
            parts = Map.copyOf(parts);
        }
    }

    public RepartitionObservee {
        types = Map.copyOf(types);
        parts = Map.copyOf(parts);
    }

    /** Aucune popularité : parts égales partout (ADR 0151). */
    public static RepartitionObservee aucune() {
        return new RepartitionObservee(Map.of(), Map.of());
    }

    /**
     * La configuration à estimer pour ces choix : vide si un choix n'a pas de type connu ou si un seul type est offert (sa part est
     * alors le tout, partagé également).
     */
    public Optional<TypesOffertsAuRepas> configuration(RepasDate repas, List<RecetteId> choix) {
        Set<TypePlatId> offerts = new HashSet<>();
        for (RecetteId mets : choix) {
            TypePlatId type = types.get(mets);
            if (type == null) {
                return Optional.empty();
            }
            offerts.add(type);
        }
        return offerts.size() < 2 ? Optional.empty() : Optional.of(new TypesOffertsAuRepas(repas, offerts));
    }

    /** Parts de base des choix du repas : par la popularité estimée de sa configuration, sinon égales. */
    public Base base(RepasDate repas, List<RecetteId> choix) {
        return configuration(repas, choix).map(parts::get).flatMap(prevues -> parPopularite(choix, types, prevues))
                .map(calculees -> new Base(calculees, true)).orElseGet(() -> new Base(egales(choix), false));
    }

    /**
     * Parts des choix d'un repas par la popularité prévue de leurs types (VF-89 : même règle pour le coût par convive) : vide si un choix
     * n'a pas de type, si un seul type est offert ou si aucune part prévue n'est positive.
     *
     * @param prevues part prévue de chaque type de plat offert, en fraction (0 à 1)
     */
    public static Optional<Map<RecetteId, BigDecimal>> ponderer(List<RecetteId> choix, Map<RecetteId, TypePlatId> types,
                                                               Map<TypePlatId, BigDecimal> prevues) {
        if (!types.keySet().containsAll(choix) || choix.stream().map(types::get).distinct().count() < 2) {
            return Optional.empty();
        }
        return parPopularite(choix, types, prevues);
    }

    private static Optional<Map<RecetteId, BigDecimal>> parPopularite(List<RecetteId> choix, Map<RecetteId, TypePlatId> types,
                                                                     Map<TypePlatId, BigDecimal> prevues) {
        Map<TypePlatId, Integer> metsDuType = new HashMap<>();
        choix.forEach(mets -> metsDuType.merge(types.get(mets), 1, Integer::sum));
        Map<RecetteId, BigDecimal> brutes = new HashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (RecetteId mets : choix) {
            TypePlatId type = types.get(mets);
            BigDecimal part = prevues.getOrDefault(type, BigDecimal.ZERO)
                    .divide(BigDecimal.valueOf(metsDuType.get(type)), MathContext.DECIMAL128);
            brutes.put(mets, part);
            total = total.add(part);
        }
        if (total.signum() <= 0) {
            return Optional.empty();
        }
        BigDecimal tout = total;
        Map<RecetteId, BigDecimal> ramenees = new HashMap<>();
        brutes.forEach((mets, part) -> ramenees.put(mets, part.divide(tout, MathContext.DECIMAL128)));
        return Optional.of(ramenees);
    }

    /** Parts égales entre les choix (repli de l'ADR 0151). */
    public static Map<RecetteId, BigDecimal> egales(List<RecetteId> choix) {
        Map<RecetteId, BigDecimal> egales = new HashMap<>();
        choix.forEach(mets -> egales.put(mets, BigDecimal.ONE.divide(BigDecimal.valueOf(choix.size()), MathContext.DECIMAL128)));
        return egales;
    }
}
