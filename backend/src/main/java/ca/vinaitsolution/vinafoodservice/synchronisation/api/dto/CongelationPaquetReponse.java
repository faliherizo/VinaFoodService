package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.List;

/** Registre de congélation du site : durées, surplus congelables, surplus au congélateur. */
public record CongelationPaquetReponse(List<DureePaquetReponse> durees, List<SurplusCongelablePaquetReponse> congelables,
                                       List<SurplusCongelePaquetReponse> auCongelateur) {
}
