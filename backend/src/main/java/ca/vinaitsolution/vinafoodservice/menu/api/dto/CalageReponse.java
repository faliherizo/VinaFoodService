package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;

/**
 * Durée proposée et ses facteurs ; {@code sejourLePlusLong} et {@code dureeProposee} sont nuls sans cédule ; {@code regle} est le
 * code de la règle de proposition appliquée (ex. {@code SEMAINE_COMPLETE}).
 */
public record CalageReponse(Integer sejourLePlusLong, Integer dureeProposee, List<RotationReponse> rotations, String regle) {
}
