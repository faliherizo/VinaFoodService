package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.util.Objects;

/** Ligne d'un bon transmis par API : code produit, denrée, format, quantité commandée et prix convenu par unité de commande. */
public record LigneBonVue(String codeProduit, String denree, String format, BigDecimal quantite, BigDecimal prix) {

    public LigneBonVue {
        Objects.requireNonNull(codeProduit, "codeProduit");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(prix, "prix");
    }
}
