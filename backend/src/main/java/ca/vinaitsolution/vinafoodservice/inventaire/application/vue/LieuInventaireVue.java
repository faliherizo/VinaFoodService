package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.util.UUID;

/** Lieu de stockage d'un site vu de l'inventaire (congélateur, chambre froide… : type du tenant). */
public record LieuInventaireVue(UUID id, String code, String nom) {
}
