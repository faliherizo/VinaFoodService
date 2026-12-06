package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.util.Map;
import java.util.UUID;

/** Motif de retour du catalogue désigné par le tenant : identifiant, code, libellés par langue, vigueur au jour. */
public record MotifRetourReponse(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {
}
