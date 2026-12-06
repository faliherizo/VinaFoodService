package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.util.UUID;

/** Prestataire affecté à un site un jour donné : site, organisation partenaire et son nom (VF-24). */
public record PrestataireSiteVue(UUID siteId, UUID prestataireId, String nom) {
}
