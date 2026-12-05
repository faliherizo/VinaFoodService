package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/** Paramètres d'une règle, données du tenant ; seuil nul s'il n'est pas un paramètre de la stratégie. */
public record ParametresRegleReponse(List<UUID> familles, List<AccordReponse> accords, Integer seuil, List<UUID> typesRepas,
                                     List<UUID> typesPlat) {
}
