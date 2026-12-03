package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;

/** Indicateurs retenus, dans l'ordre d'affichage. */
public record TableauDeBordDemande(List<String> indicateurs) {
}
