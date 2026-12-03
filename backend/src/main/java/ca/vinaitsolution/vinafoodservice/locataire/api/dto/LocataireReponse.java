package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.util.List;
import java.util.UUID;

/** {@code statut} : ACTIF ou SUSPENDU ; {@code motifSuspension} absent (null) pour un tenant actif. */
public record LocataireReponse(UUID id, String code, String nom, List<String> languesActives, String fuseauHoraire,
                               String administrateurInitial, String statut, String motifSuspension) {
}
