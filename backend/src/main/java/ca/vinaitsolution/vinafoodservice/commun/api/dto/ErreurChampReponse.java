package ca.vinaitsolution.vinafoodservice.commun.api.dto;

/** Erreur d'un champ dans un problème RFC 9457 : chemin du champ et code stable à traduire par le client. */
public record ErreurChampReponse(String champ, String code) {
}
