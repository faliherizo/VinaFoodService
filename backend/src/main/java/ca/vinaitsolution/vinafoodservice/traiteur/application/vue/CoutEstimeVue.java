package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.math.BigDecimal;
import java.util.Optional;

/** Coût estimé d'une proposition ; montant absent pour qui ne lit pas les coûts du site. */
public record CoutEstimeVue(Optional<BigDecimal> montant, boolean estPartiel) {
}
