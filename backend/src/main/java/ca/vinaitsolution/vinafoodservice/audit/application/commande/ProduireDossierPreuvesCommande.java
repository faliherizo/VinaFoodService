package ca.vinaitsolution.vinafoodservice.audit.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Optional;

/** Dossier de preuves d'une période de jours inclusifs (MT-09 c, règle 3). */
public record ProduireDossierPreuvesCommande(LocataireId locataire, Optional<LocalDate> debut, Optional<LocalDate> fin) {
}
