package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.time.Instant;

/** Donnée du serveur en conflit : auteur (nom affiché, absent s'il est inconnu) et instant. */
public record ConflitSynchronisationReponse(String auteur, Instant modifieLe) {
}
