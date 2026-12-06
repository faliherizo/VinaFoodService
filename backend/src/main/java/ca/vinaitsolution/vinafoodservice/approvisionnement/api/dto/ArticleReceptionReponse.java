package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Article attendu : denrée, unité principale, article (code, format, facteur), quantité commandée, prix convenu, dernier constat. */
public record ArticleReceptionReponse(UUID denreeId, String denree, UUID uniteId, String codeProduit, String format, BigDecimal facteur,
                                      BigDecimal commandee, BigDecimal prix, ConstatReceptionReponse constat) {
}
