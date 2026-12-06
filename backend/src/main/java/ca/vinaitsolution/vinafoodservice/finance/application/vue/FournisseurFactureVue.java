package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.util.UUID;

/** Fournisseur tel que le contrôle des prix le présente : identifiant et nom retenu sur ses factures. */
public record FournisseurFactureVue(UUID id, String nom) {
}
