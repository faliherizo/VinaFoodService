package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Unité de commande d'un article : code produit, format (« Caisse de 10 kg ») et facteur, le nombre d'unités principales de la denrée
 * qu'elle contient (ADR 0108), strictement positif.
 */
public record Conditionnement(String codeProduit, String format, BigDecimal facteur) {

    public Conditionnement {
        Objects.requireNonNull(codeProduit, "codeProduit");
        Objects.requireNonNull(format, "format");
        if (facteur.signum() <= 0) {
            throw new IllegalArgumentException("Facteur de conditionnement non positif");
        }
    }
}
