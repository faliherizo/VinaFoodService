package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;

import java.time.LocalDate;
import java.util.Optional;

/** Fin d'une affectation : le prestataire dessert le site jusqu'à la veille de {@code date}. */
public record TerminerAffectationCommande(LocataireId locataire, PartenaireId partenaire, AffectationId affectation,
                                          Optional<LocalDate> date) {
}
