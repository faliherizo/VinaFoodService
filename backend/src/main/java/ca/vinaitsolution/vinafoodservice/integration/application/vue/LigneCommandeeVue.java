package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.util.Objects;

/** Ligne d'une commande envoyée : code produit, denrée, format et quantité en unités de commande (ADR 0103). */
public record LigneCommandeeVue(String codeProduit, String denree, String format, BigDecimal quantite) {

    public LigneCommandeeVue {
        Objects.requireNonNull(codeProduit, "codeProduit");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(quantite, "quantite");
    }
}
