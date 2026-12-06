package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;

import java.math.BigDecimal;
import java.util.Objects;

/** Somme signée des mouvements d'une origine pour une denrée, dans l'unité principale de leur écriture. */
public record QuantiteOrigineVue(BigDecimal quantite, UniteId unite) {

    public QuantiteOrigineVue {
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(unite, "unite");
    }
}
