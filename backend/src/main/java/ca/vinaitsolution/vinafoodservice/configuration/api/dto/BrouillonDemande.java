package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;

/** Champs du brouillon courant ou de la version suivante. */
public record BrouillonDemande(List<ChampDemande> champs) {
}
