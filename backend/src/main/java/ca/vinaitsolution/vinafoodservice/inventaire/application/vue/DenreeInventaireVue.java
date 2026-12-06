package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ConversionsDenree;

import java.util.UUID;

/** Denrée du catalogue vue de l'inventaire (retirées comprises) : code, nom, état, unité principale et conversions. */
public record DenreeInventaireVue(UUID id, String code, String nom, boolean estActive, ConversionsDenree conversions) {
}
