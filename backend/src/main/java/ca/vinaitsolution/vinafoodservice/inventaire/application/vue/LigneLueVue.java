package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/** Ligne d'une prise telle que lue : compte, confirmation, et théorique et écart figés à la terminaison. */
public record LigneLueVue(UUID denreeId, Optional<BigDecimal> quantite, boolean estConfirmee, Optional<BigDecimal> theorique) {
}
