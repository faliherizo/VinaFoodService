package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Echeance;

import java.util.Optional;

/** Inscription du registre de congélation, avec le nom affiché de son auteur et l'échéance de sa date limite vue d'aujourd'hui. */
public record CongelationVue(CongelationLueVue congelation, Optional<String> nomAuteur, Optional<Echeance> echeance) {
}
