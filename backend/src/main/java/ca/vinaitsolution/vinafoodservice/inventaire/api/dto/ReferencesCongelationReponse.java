package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.List;

/** Lieux de stockage du site, durées de conservation du tenant et surplus congelables, pour la saisie d'une congélation. */
public record ReferencesCongelationReponse(List<LieuCongelationReponse> lieux, List<ReferenceInventaireReponse> durees,
                                           List<SurplusCongelableReponse> surplus) {
}
