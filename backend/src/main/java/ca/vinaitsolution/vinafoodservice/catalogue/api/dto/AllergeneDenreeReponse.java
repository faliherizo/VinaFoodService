package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.UUID;

/** Allergène déclaré : {@code CONTIENT} ou {@code TRACES}. */
public record AllergeneDenreeReponse(UUID allergeneId, String presence) {
}
