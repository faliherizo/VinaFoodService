package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.util.UUID;

/** Prestataire affecté à un site un jour donné, tel que l'organisation le publie. */
public record PrestataireSiteFinanceVue(UUID siteId, UUID prestataireId, String nom) {
}
