package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.util.List;

/** Codes des modules à désactiver ; tous les autres modules du tenant sont actifs. */
public record ModulesLocataireDemande(List<String> inactifs) {
}
