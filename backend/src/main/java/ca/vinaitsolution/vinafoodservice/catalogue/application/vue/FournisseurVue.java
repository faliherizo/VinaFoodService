package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.util.UUID;

/** Fournisseur du tenant tel que proposé pour un article : organisation partenaire de nature fournisseur. */
public record FournisseurVue(UUID id, String code, String nom) {
}
