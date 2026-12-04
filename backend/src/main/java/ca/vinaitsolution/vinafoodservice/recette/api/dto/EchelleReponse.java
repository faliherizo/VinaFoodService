package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;

/** Portions à produire et facteur indicatif (EF-05). */
public record EchelleReponse(int portions, BigDecimal facteur) {
}
