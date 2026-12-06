package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Site (exigé), sens ({@code ENVOYES} par défaut, {@code RECUS}, {@code A_APPROUVER}) et page. */
public record TransfertsDemande(UUID siteId, String sens, Integer page, Integer taille) {
}
