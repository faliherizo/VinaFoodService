package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Réemploi des surplus utilisables d'un site un jour, et le cycle en cours examiné ({@code null} : aucun). */
public record ReemploisReponse(LocalDate jour, UUID cycleId, List<ReemploiSurplusReponse> reemplois) {
}
