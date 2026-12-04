package ca.vinaitsolution.vinafoodservice.tarification.application.critere;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;

import java.util.Optional;

/** Filtres de la liste des listes de prix : un fournisseur, et « en quarantaine » (listes en examen ou rejetées). */
public record CriteresListesPrix(Optional<FournisseurId> fournisseur, boolean quarantaine) {
}
