package ca.vinaitsolution.vinafoodservice.retention.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Demande de disposition : catégorie, famille, demandeur, approbateur et volume une fois approuvée (champs nuls sinon). */
public record DispositionReponse(UUID id, String categorie, String famille, String demandeePar, Instant demandeeLe, String approuveePar,
                                 Instant approuveeLe, Integer volume) {
}
