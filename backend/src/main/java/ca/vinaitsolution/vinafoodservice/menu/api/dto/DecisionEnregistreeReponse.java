package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

/** Décision enregistrée et version du cycle qui en résulte. */
public record DecisionEnregistreeReponse(UUID id, long version) {
}
