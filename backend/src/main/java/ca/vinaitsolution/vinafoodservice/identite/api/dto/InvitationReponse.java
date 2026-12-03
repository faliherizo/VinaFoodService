package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.time.Instant;

/** Code d'invitation, rendu une seule fois. */
public record InvitationReponse(String code, Instant expireLe) {
}
