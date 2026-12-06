package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Transfert envoyé : identifiant, numéro et état ({@code A_APPROUVER} ou {@code EN_TRANSIT}). */
public record TransfertCreeReponse(UUID id, String numero, String etat) {
}
