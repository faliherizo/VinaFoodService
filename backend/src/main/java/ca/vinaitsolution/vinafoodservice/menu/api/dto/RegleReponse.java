package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

/** Règle de composition ; {@code typeSiteId} : portée (VF-90 ; nul : tous les sites). */
public record RegleReponse(UUID id, String strategie, ParametresRegleReponse parametres, String severite, boolean estActive,
                           long version, UUID typeSiteId) {
}
