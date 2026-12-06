package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.util.UUID;

/** Mets du bottin ayant une version active, proposable par le chef (en portions). */
public record MetsTraiteurVue(UUID id, String nom) {
}
