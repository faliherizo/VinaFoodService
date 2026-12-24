package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Rattachement de l'utilisateur en vigueur aujourd'hui (ADR 0201) : {@code DONNEUR_ORDRE}, {@code ORGANISATION_PARTENAIRE} (avec
 * {@code partenaireId}) ou {@code AUCUN} (aucun accès) ; {@code depuis} : premier jour de la période en vigueur ; {@code periodes} :
 * l'historique daté, la plus récente d'abord (au plus 200).
 */
public record OrganisationUtilisateurReponse(String rattachement, UUID partenaireId, LocalDate depuis, List<Periode> periodes) {

    /** Période {@code [debut, fin)} ; {@code fin} nulle : en cours. */
    public record Periode(String rattachement, UUID partenaireId, LocalDate debut, LocalDate fin) {
    }
}
