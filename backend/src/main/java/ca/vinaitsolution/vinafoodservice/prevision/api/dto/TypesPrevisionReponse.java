package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Types de repas, de travaux et d'événements des catalogues désignés par le tenant, retirés compris (VF-16, ADR 0005). */
public record TypesPrevisionReponse(List<Type> repas, List<Type> travaux, List<Type> evenements) {

    /** Valeur d'un catalogue désigné, libellée par langue. */
    public record Type(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {
    }
}
