package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.Map;

/** Profil OData du connecteur comptable (VF-47) et sa version : 0 tant que le profil par défaut s'applique. */
public record ProfilODataReponse(Map<String, String> collections, Map<String, String> champs, String filtreIncremental,
                                 String envoiSecret, long version) {
}
