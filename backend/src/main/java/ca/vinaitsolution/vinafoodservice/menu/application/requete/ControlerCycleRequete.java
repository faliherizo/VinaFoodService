package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.time.LocalDate;
import java.util.Optional;

/** Contrôle d'un cycle à la date des prix (absente : le jour de l'horloge). */
public record ControlerCycleRequete(LocataireId locataire, CycleId cycle, Optional<LocalDate> date) {
}
