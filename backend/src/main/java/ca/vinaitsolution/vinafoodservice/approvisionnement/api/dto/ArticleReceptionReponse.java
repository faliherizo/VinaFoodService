package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Article attendu : denrée, unité principale, article (code, format, facteur), quantité attendue par cette réception ({@code commandee} :
 * le reliquat pour une réception suivante, VF-91), quantité commandée à l'origine, prix convenu, quantité restant à livrer après le
 * dernier constat ({@code null} sans constat), dernier constat et photos de non-conformité.
 */
public record ArticleReceptionReponse(UUID denreeId, String denree, UUID uniteId, String codeProduit, String format, BigDecimal facteur,
                                      BigDecimal commandee, BigDecimal commandeeInitiale, BigDecimal prix, BigDecimal restante,
                                      ConstatReceptionReponse constat, List<PhotoConstatReponse> photos) {

    public ArticleReceptionReponse {
        photos = List.copyOf(photos);
    }
}
