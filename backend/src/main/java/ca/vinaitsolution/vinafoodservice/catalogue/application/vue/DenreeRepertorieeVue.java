package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Denrée publiée aux autres modules (VF-04) : code, nom, état, unité principale, conversions vers l'unité principale (unité →
 * facteur) et allergènes déclarés (allergène → {@code CONTIENT} ou {@code TRACES}).
 */
public record DenreeRepertorieeVue(UUID id, String code, String nom, boolean estActive, UUID unitePrincipaleId,
                                   Map<UUID, BigDecimal> conversions, Map<UUID, String> allergenes) {

    public DenreeRepertorieeVue {
        conversions = Map.copyOf(conversions);
        allergenes = Map.copyOf(allergenes);
    }
}
