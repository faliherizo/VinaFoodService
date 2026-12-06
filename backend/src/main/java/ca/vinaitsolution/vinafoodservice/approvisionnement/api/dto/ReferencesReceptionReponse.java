package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.util.List;

/** Références de la réception : motifs de retour (vides sans désignation, ADR 0005). */
public record ReferencesReceptionReponse(List<MotifRetourReponse> motifsRetour) {
}
