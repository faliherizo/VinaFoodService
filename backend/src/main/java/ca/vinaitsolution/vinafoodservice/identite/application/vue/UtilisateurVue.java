package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.UUID;

public record UtilisateurVue(UUID id, String sujet, String nomAffiche, boolean estActif) {
}
