package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

/** Canal d'envoi d'un fournisseur : courriel avisé (absent : portail seulement) et version (aussi en {@code ETag}, 0 si jamais réglé). */
public record CanalReponse(String courriel, long version) {
}
