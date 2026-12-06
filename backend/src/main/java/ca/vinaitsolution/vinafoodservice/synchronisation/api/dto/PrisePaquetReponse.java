package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Prise d'inventaire en cours et ses lignes. */
public record PrisePaquetReponse(UUID id, Instant commenceeLe, List<LignePrisePaquetReponse> lignes) {
}
