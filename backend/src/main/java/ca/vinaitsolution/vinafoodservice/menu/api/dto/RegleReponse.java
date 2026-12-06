package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

public record RegleReponse(UUID id, String strategie, ParametresRegleReponse parametres, String severite, boolean estActive,
                           long version) {
}
