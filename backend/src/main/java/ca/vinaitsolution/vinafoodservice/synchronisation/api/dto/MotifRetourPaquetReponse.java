package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.Map;
import java.util.UUID;

/** Motif de retour en vigueur du catalogue désigné par le tenant, libellé par langue. */
public record MotifRetourPaquetReponse(UUID id, String code, Map<String, String> libelles) {
}
