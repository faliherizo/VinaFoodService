package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Nouveau site ; tout est facultatif sauf le code et le nom (fuseau : celui de la plateforme par défaut). */
public record NouvelleInstallationDemande(String code, String nom, LocalDate activeDu, UUID typeId, UUID regionId, String fuseau,
                                          Integer capacite) {
}
