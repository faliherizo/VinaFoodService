package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.time.LocalDate;
import java.util.Optional;

/** Calendrier d'un cycle, du premier au dernier jour inclus. */
public record CalendrierCycleRequete(LocataireId locataire, CycleId cycle, Optional<LocalDate> du, Optional<LocalDate> au) {
}
