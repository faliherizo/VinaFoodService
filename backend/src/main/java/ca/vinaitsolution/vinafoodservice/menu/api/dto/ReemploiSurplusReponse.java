package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Réemploi d'un surplus (EF-48) ; {@code etat} : PROPOSE, ACCEPTE, REFUSE ou AUCUN (à congeler avant {@code congelerAvant}). */
public record ReemploiSurplusReponse(UUID surplusId, String etat, LocalDate date, Integer jourCycle, UUID typeRepasId, UUID remplaceId,
                                     LocalDate congelerAvant) {
}
