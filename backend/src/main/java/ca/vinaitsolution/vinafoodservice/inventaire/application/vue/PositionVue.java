package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Position lue d'une denrée à un site : quantité théorique et valeur (sommes du journal). */
public record PositionVue(UUID denreeId, BigDecimal quantite, BigDecimal valeur) {
}
