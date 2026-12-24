package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Articles du fournisseur de la commande qui peuvent être livrés à la place d'un article (VF-91). */
public record SubstitutsReceptionReponse(List<Substitut> substituts) {

    /** Article, denrée et son nom, unité principale, code, format, facteur et prix convenu au jour de la livraison. */
    public record Substitut(UUID articleId, UUID denreeId, String denree, UUID uniteId, String codeProduit, String format,
                            BigDecimal facteur, BigDecimal prix) {
    }

    public SubstitutsReceptionReponse {
        substituts = List.copyOf(substituts);
    }
}
