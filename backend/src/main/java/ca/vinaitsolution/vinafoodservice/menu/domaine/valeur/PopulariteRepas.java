package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Popularité prévue des mets d'un repas du cycle (VF-17, EF-24), en pourcentage : la part prévue de son type de plat, partagée
 * également entre les mets de ce type servis au même repas. Un mets sans type, ou d'un repas non estimé, n'a pas de popularité.
 */
public record PopulariteRepas(boolean estimee, int observations, Map<RecetteId, BigDecimal> parMets) {

    public PopulariteRepas {
        parMets = Map.copyOf(parMets);
    }

    /**
     * Répartit les parts prévues par type (vides : repas non estimé) entre les choix du repas.
     *
     * @param types type de plat de chaque mets connu
     */
    public static PopulariteRepas repartir(List<RecetteId> choix, Map<RecetteId, TypePlatId> types, Map<TypePlatId, BigDecimal> parts,
                                           int observations) {
        Map<RecetteId, BigDecimal> parMets = new LinkedHashMap<>();
        choix.stream().filter(mets -> types.containsKey(mets) && parts.containsKey(types.get(mets))).forEach(mets -> {
            TypePlatId type = types.get(mets);
            long memeType = choix.stream().filter(autre -> type.equals(types.get(autre))).count();
            parMets.put(mets, parts.get(type).divide(BigDecimal.valueOf(memeType), 1, RoundingMode.HALF_UP));
        });
        return new PopulariteRepas(!parts.isEmpty(), observations, parMets);
    }

    /** Popularité prévue d'un mets du repas ; aucune s'il n'a pas de type ou si le repas n'est pas estimé. */
    public Optional<BigDecimal> de(RecetteId mets) {
        return Optional.ofNullable(parMets.get(mets));
    }
}
