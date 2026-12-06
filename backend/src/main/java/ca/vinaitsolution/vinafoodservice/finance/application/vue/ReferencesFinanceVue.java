package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Référentiels de l'écran des transferts : types de charges internes et unités désignés, sites du tenant (avec ceux que
 * l'utilisateur lit et ceux d'où il peut envoyer), seuil d'approbation, rôles non désignés.
 */
public record ReferencesFinanceVue(List<ReferenceFinanceVue> typesCharge, List<ReferenceFinanceVue> unites, Sites sites,
                                   Optional<BigDecimal> seuilApprobation, List<String> cataloguesManquants) {

    /** Sites du tenant ; sous-ensembles lisibles et émetteurs selon la portée de l'utilisateur (ADR 0101). */
    public record Sites(List<SiteFinanceVue> tous, List<UUID> lisibles, List<UUID> emetteurs) {

        public Sites {
            tous = List.copyOf(tous);
            lisibles = List.copyOf(lisibles);
            emetteurs = List.copyOf(emetteurs);
        }
    }

    public ReferencesFinanceVue {
        typesCharge = List.copyOf(typesCharge);
        unites = List.copyOf(unites);
        cataloguesManquants = List.copyOf(cataloguesManquants);
    }
}
