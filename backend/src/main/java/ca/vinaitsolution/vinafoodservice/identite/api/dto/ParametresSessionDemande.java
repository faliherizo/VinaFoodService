package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import tools.jackson.databind.JsonNode;

/**
 * Délai d'inactivité (obligatoire) et durée absolue d'une session (facultative, plus stricte que celle de la plateforme). ADR 0044 :
 * {@code dureeAbsolueMinutes} absent conserve la durée du tenant ; {@code null} explicite s'en remet à celle de la plateforme ; un
 * nombre la fixe. Un record Jackson ne distingue pas un champ absent d'un {@code null} : le corps est donc lu comme un arbre, sans quoi
 * un client qui n'envoie que le délai d'inactivité effacerait la durée absolue du tenant (API3:2023).
 */
public record ParametresSessionDemande(Integer inactiviteMinutes, Integer dureeAbsolueMinutes,
                                       @JsonIgnore boolean estDureeAbsolueFournie) {

    static final String INACTIVITE = "inactiviteMinutes";
    static final String DUREE_ABSOLUE = "dureeAbsolueMinutes";

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ParametresSessionDemande depuis(JsonNode corps) {
        JsonNode duree = corps.get(DUREE_ABSOLUE);
        return new ParametresSessionDemande(entier(corps.get(INACTIVITE)), entier(duree), duree != null);
    }

    private static Integer entier(JsonNode champ) {
        return champ == null || champ.isNull() ? null : champ.intValue();
    }
}
