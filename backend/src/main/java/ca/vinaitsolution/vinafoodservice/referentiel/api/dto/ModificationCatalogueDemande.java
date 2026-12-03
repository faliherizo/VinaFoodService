package ca.vinaitsolution.vinafoodservice.referentiel.api.dto;

import java.util.Map;

/** Seuls les libellés d'un catalogue se modifient : son code n'est pas accepté (MT-04 bis, H-1). */
public record ModificationCatalogueDemande(Map<String, String> libelles) {
}
