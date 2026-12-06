package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.List;

/** Hôtes que les connecteurs du tenant peuvent joindre (motifs exacts ou {@code *.domaine}) et version (à renvoyer en If-Match). */
public record HotesAutorisesReponse(List<String> hotes, long version) {
}
