package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.util.UUID;

/** Mets actif du bottin, proposable en portions. */
public record MetsTraiteurReponse(UUID id, String nom) {
}
