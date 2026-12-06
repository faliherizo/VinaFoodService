package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

/** Accord proscrit saisi entre deux familles d'aliments (une famille absente est refusée sur {@code parametres.accords}). */
public record AccordDemande(UUID premiere, UUID seconde) {
}
