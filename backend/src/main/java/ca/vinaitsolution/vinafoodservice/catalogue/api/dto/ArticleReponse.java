package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Article d'un fournisseur ; {@code facteur} : unités principales par unité de commande. */
public record ArticleReponse(UUID id, UUID fournisseurId, String codeProduit, String format, UUID uniteCommandeId, BigDecimal facteur,
                             boolean estActif) {
}
