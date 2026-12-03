package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Taxe de la plateforme (MT-10 c). */
public record TaxeVue(UUID id, String code, String libelle, BigDecimal taux, int ordre, boolean estActive) {
}
