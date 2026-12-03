package ca.vinaitsolution.vinafoodservice.audit.api.dto;

import java.util.List;

/** Version d'un objet et ses écarts avec la précédente (CA-3). */
public record VersionJournalReponse(EntreeJournalReponse entree, List<EcartReponse> ecarts) {
}
