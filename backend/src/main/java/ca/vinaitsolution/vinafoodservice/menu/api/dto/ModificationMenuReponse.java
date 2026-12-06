package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Remplacement d'un repas (EF-27) : choix avant et après, motif (nul s'il n'a pas été donné), sujet de l'auteur, instant. */
public record ModificationMenuReponse(int jour, UUID typeRepasId, List<UUID> avant, List<UUID> apres, String motif, String auteur,
                                      Instant le) {
}
