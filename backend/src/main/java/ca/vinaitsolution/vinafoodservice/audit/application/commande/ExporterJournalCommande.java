package ca.vinaitsolution.vinafoodservice.audit.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Optional;

/** Export de preuve du journal d'une période (MT-05, règle 5, CA-5). */
public record ExporterJournalCommande(LocataireId locataire, Optional<LocalDate> debut, Optional<LocalDate> fin, Optional<String> format) {
}
