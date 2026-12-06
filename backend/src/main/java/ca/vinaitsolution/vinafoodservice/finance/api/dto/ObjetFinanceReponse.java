package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Denrée (unité principale) ou mets (sans unité : en portions) transférable. */
public record ObjetFinanceReponse(UUID id, String nom, UUID uniteId) {
}
