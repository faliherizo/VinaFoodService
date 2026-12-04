package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.util.UUID;

/** Allergène déclaré pour une denrée ; la présence est le nom de la valeur du domaine ({@code CONTIENT}, {@code TRACES}). */
public record AllergeneDenreeVue(UUID allergeneId, String presence) {
}
