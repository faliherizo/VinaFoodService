package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.math.BigDecimal;

/** Portions à produire et facteur indicatif de la mise à l'échelle (EF-05). */
public record EchelleVue(int portions, BigDecimal facteur) {
}
