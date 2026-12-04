package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.util.List;
import java.util.UUID;

public record ContingentReponse(UUID id, String nom, int effectif, List<CeduleReponse> cedules) {
}
