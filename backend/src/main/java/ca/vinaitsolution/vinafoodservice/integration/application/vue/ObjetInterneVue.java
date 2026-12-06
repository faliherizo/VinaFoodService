package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.UUID;

/** Objet interne qu'une correspondance peut désigner (VF-27) : site ou fournisseur, avec son code et son nom. */
public record ObjetInterneVue(UUID id, String code, String nom) {
}
