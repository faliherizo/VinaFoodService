package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.util.List;

/** Module d'un tenant : code, appartenance au socle (non désactivable), état, modules dont il dépend. */
public record ModuleLocataireReponse(String code, boolean estSocle, boolean estActif, List<String> dependances) {
}
