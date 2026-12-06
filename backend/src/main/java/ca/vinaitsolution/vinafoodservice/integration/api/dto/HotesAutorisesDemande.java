package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.List;

/** Liste complète des hôtes autorisés (au plus 20), qui remplace la précédente. */
public record HotesAutorisesDemande(List<String> hotes) {
}
