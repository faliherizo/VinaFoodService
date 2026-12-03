package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;
import java.util.Map;

/** Création d'un formulaire : code, libellés, champs de la version 1. */
public record FormulaireDemande(String code, Map<String, String> libelles, List<ChampDemande> champs) {
}
