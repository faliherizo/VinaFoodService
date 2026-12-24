package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Paramètres de requête du coût d'une version : site (requis), date des prix (le jour si absente), portions à produire (les portions
 * de base si absentes) et composantes choisies {@code rang:denreeId} (répétable).
 */
public record CoutVersionDemande(UUID siteId, @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, Integer portions,
                                 List<String> substitution) {
}
