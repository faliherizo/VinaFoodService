package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.UUID;

/**
 * Filtres et page des lots d'un site : une denrée ; {@code aEcheance} : ceux qui approchent de leur échéance ou l'ont passée ;
 * {@code numero} : ceux dont le numéro de lot du fournisseur contient ce texte, sans égard à la casse (≤ 40 caractères).
 */
public record LotsDemande(Integer page, Integer taille, UUID denreeId, Boolean aEcheance, String numero) {
}
