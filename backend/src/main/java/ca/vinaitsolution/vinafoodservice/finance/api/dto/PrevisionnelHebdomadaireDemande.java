package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Semaine ISO de fin de la fenêtre de six semaines et site facultatif. */
public record PrevisionnelHebdomadaireDemande(String semaine, UUID siteId) {
}
