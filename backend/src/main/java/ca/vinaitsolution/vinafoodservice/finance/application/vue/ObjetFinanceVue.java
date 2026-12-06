package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Denrée (avec son unité principale) ou mets (sans unité : en portions) qu'un transfert peut déplacer. */
public record ObjetFinanceVue(UUID id, String nom, boolean estActif, Optional<UUID> uniteId) {
}
