package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.UUID;

/** Allergène déclaré et sa présence ({@code CONTIENT} ou {@code TRACES}). */
public record AllergeneDemande(UUID allergeneId, String presence) {
}
