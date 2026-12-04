package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.List;
import java.util.UUID;

/** Allergène calculé (EF-03), sa présence et les denrées qui l'apportent. */
public record AllergeneRecetteReponse(UUID allergeneId, String presence, List<String> denrees) {
}
