package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Article du fournisseur à substituer : article, denrée, unité principale, conditionnement et prix convenu au jour (VF-91). */
public record SubstitutVue(UUID articleId, UUID denreeId, String denree, UUID uniteId, String codeProduit, String format,
                           BigDecimal facteur, BigDecimal prix) {
}
