package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import java.util.Optional;

/** Résultat de la vérification de la chaîne du tenant (MT-05, règle 3, CA-4). */
public record VerificationChaineVue(boolean estIntegre, long entrees, Optional<Long> premierRangAltere) {
}
