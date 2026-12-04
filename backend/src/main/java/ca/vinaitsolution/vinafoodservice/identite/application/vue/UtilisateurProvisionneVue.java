package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.UUID;

/** Compte provisionné tel que le sert SCIM : identifiant, nom d'utilisateur, nom affiché, identifiant externe, état. */
public record UtilisateurProvisionneVue(UUID id, String nomUtilisateur, String nomAffiche, String identifiantExterne, boolean actif) {
}
