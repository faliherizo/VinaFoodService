package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.Optional;
import java.util.UUID;

/** Journée d'exception d'un jour du cycle : journée thématique du catalogue désigné. */
public record PrevoirJourneeExceptionCommande(LocataireId locataire, CycleId cycle, int jour, Optional<UUID> journeeThematiqueId) {
}
