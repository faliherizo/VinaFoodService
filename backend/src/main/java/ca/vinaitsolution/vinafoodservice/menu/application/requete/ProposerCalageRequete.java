package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Durée proposée pour un cycle de ce site commençant ce jour. */
public record ProposerCalageRequete(LocataireId locataire, Optional<UUID> siteId, Optional<LocalDate> debut) {
}
