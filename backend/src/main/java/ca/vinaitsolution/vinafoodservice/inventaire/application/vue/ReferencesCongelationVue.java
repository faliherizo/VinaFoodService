package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.util.List;

/**
 * Ce que la saisie d'une congélation propose pour un site : ses lieux de stockage, les durées de conservation du référentiel du tenant
 * (codes ISO 8601 lisibles seulement) et les surplus encore utilisables qu'on peut congeler.
 */
public record ReferencesCongelationVue(List<LieuInventaireVue> lieux, List<ReferenceInventaireVue> durees,
                                       List<SurplusCongelableVue> surplus) {

    public ReferencesCongelationVue {
        lieux = List.copyOf(lieux);
        durees = List.copyOf(durees);
        surplus = List.copyOf(surplus);
    }
}
