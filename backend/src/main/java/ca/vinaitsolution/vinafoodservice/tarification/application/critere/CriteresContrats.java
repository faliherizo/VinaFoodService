package ca.vinaitsolution.vinafoodservice.tarification.application.critere;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;

import java.time.LocalDate;
import java.util.Optional;

/** Filtre fournisseur de la liste des contrats, et le jour auquel leur état est évalué. */
public record CriteresContrats(Optional<FournisseurId> fournisseur, LocalDate aujourdhui) {
}
