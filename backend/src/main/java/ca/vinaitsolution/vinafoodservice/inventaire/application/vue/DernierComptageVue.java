package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Dernier compte d'une denrée à une prise terminée du site : quantité, instant de la terminaison et théorique figé. */
public record DernierComptageVue(UUID denreeId, BigDecimal quantite, Instant le, BigDecimal theorique) {
}
