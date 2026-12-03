package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Formulaire et ses versions (rédaction, publication). */
public record FormulaireReponse(UUID id, String code, Map<String, String> libelles, List<VersionReponse> versions) {

    /** Version : numéro, champs, rédigée par, publiée par (absent pour le brouillon). */
    public record VersionReponse(int numero, List<ChampReponse> champs, String redigePar, String publiePar) {
    }
}
