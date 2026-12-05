package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Denrée publiée aux autres modules (VF-04) : code, nom, état, catégorie (VF-05 : une substitution reste dans la catégorie), unité principale, conversions vers l'unité principale (unité →
 * facteur), allergènes déclarés (allergène → {@code CONTIENT} ou {@code TRACES}) et valeurs nutritives (VF-05b ; absentes si
 * aucune n'est déclarée).
 */
public record DenreeRepertorieeVue(UUID id, String code, String nom, boolean estActive, UUID categorieId, UUID unitePrincipaleId,
                                   Map<UUID, BigDecimal> conversions, Map<UUID, String> allergenes,
                                   Optional<NutritionRepertorieeVue> nutrition) {

    public DenreeRepertorieeVue {
        conversions = Map.copyOf(conversions);
        allergenes = Map.copyOf(allergenes);
    }
}
