package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.util.UUID;

/** Fournisseur ou site proposé dans les listes de choix : identifiant, code et nom. */
public record ReferenceVue(UUID id, String code, String nom) {
}
