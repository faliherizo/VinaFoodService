package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Budget créé et sa version. */
public record BudgetCreeReponse(UUID id, long version) {
}
