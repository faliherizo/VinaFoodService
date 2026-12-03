package ca.vinaitsolution.vinafoodservice.audit.api.dto;

import java.time.Instant;
import java.util.Map;

/** Entrée du journal de configuration : qui, quand, quoi (domaine, objet, version), contenu soumis et chaînage. */
public record EntreeJournalReponse(long rang, Instant horodatage, String acteur, String domaine, String objet, int version,
                                   Map<String, String> contenu, String empreintePrecedente, String empreinte) {
}
