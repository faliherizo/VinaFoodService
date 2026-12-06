package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.util.List;
import java.util.UUID;

/** Types de plat offerts ensemble à un repas et nombre de services observés ainsi (VF-17). */
public record ChoixObservesReponse(List<UUID> typesPlat, int observations) {
}
