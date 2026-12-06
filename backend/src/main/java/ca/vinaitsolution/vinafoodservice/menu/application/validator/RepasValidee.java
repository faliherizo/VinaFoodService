package ca.vinaitsolution.vinafoodservice.menu.application.validator;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;

import java.util.Optional;

/** Repas saisi, validé : repas du cycle, choix et motif. */
public record RepasValidee(RepasDuCycle repas, ChoixRepas choix, Optional<Motif> motif) {
}
