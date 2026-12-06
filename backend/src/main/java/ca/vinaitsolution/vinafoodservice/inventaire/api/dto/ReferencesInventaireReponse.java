package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.List;

/** Références de l'inventaire du tenant. */
public record ReferencesInventaireReponse(List<ReferenceInventaireReponse> motifs, List<ReferenceInventaireReponse> periodicites, List<ReferenceInventaireReponse> unites) {
}
