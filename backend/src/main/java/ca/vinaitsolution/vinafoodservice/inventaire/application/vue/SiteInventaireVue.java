package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.util.UUID;

/** Site du tenant vu de l'inventaire : code, nom, fuseau IANA (bornes des jours d'une période). */
public record SiteInventaireVue(UUID id, String code, String nom, String fuseau) {
}
