package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.Map;

/** Profil de démonstration proposé à la connexion : code, libellés par langue, portée. */
public record ProfilDemonstrationReponse(String code, Map<String, String> libelles, String portee) {
}
