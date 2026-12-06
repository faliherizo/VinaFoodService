package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.util.UUID;

/** Site du tenant tel que la finance le présente : code, nom, ouvert au jour. */
public record SiteFinanceVue(UUID id, String code, String nom, boolean estActif) {
}
