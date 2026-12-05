package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

/** Accord proscrit entre deux familles d'aliments. */
public record AccordReponse(UUID premiere, UUID seconde) {
}
