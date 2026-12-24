package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.UUID;

/** Lieu de stockage du site d'une commande, offert au constat (VF-91). */
public record LieuReceptionVue(UUID id, String code, String nom) {
}
