package ca.vinaitsolution.vinafoodservice.referentiel.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record NouvelleCorrespondanceDemande(String systemeSource, String codeSource, UUID valeurId, LocalDate effetDu) {
}
