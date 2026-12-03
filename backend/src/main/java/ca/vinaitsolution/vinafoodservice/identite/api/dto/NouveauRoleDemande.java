package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.Set;

public record NouveauRoleDemande(String code, String nom, Set<String> permissions) {
}
