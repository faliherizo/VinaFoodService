package ca.vinaitsolution.vinafoodservice.menu.application.validator;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;

import java.util.Optional;

/** Repas saisi, validé : repas du cycle, choix, variantes servies de ses mets (VF-89) et motif. */
public record RepasValidee(RepasDuCycle repas, ChoixRepas choix, VariantesRepas variantes, Optional<Motif> motif) {
}
