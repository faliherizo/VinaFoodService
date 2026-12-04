package ca.vinaitsolution.vinafoodservice.referentiel.application.vue;

import java.util.List;

/** Gabarit de référentiels nommé et versionné (VF-00b, ADR 0106) : les types qu'un tenant neuf reçoit comme catalogues. */
public record GabaritVue(String code, int version, List<CatalogueGabaritVue> catalogues) {

    public GabaritVue {
        catalogues = List.copyOf(catalogues);
    }

    /** Désignation consignée au journal de configuration : code et version ({@code services-alimentaires@1}). */
    public String designation() {
        return code + "@" + version;
    }
}
