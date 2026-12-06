package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Semaine ISO {@code AAAA-Www} (exigée), fournisseur et site facultatifs, lignes en écart seulement, page. */
public record ControleHebdomadaireDemande(String semaine, UUID fournisseurId, UUID siteId, Boolean ecartsSeulement, Integer page,
                                          Integer taille) {
}
