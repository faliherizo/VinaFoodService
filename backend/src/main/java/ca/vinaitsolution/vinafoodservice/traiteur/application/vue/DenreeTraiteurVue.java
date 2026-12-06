package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.util.UUID;

/** Denrée du catalogue proposable par le chef : nom, état et unité principale (la quantité proposée s'y exprime). */
public record DenreeTraiteurVue(UUID id, String nom, boolean estActive, UUID unitePrincipaleId) {
}
