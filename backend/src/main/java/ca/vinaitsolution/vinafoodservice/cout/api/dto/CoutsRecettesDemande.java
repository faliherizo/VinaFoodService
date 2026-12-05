package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.UUID;

/** Paramètres de requête des coûts : site (requis), date des prix (le jour si absente), type de plat, page et taille. */
public record CoutsRecettesDemande(UUID siteId, @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, UUID typePlatId,
                                   Integer page, Integer taille) {
}
