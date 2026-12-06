package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/** Ligne d'une commande envoyée, telle que la compare l'avis de livraison : article, denrée, format et quantité commandée. */
public record LigneCommandee(CodeProduit code, String denree, String format, BigDecimal quantite) {

    public LigneCommandee {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(quantite, "quantite");
    }
}
