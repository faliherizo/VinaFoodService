package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.util.List;

/** Références de l'inventaire : motifs d'ajustement, périodicités, unités ; une liste vide sans désignation (ADR 0005). */
public record ReferencesInventaireVue(List<ReferenceInventaireVue> motifs, List<ReferenceInventaireVue> periodicites,
                                      List<ReferenceInventaireVue> unites) {

    public ReferencesInventaireVue {
        motifs = List.copyOf(motifs);
        periodicites = List.copyOf(periodicites);
        unites = List.copyOf(unites);
    }
}
