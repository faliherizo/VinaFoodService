package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;

import java.time.LocalDate;
import java.util.Optional;

/** Affectation d'un prestataire à un site ; un site ou un début absent est une erreur de champ. */
public record AffecterPartenaireCommande(LocataireId locataire, PartenaireId partenaire, Optional<InstallationId> installation,
                                         Periode periode) {

    /** Période saisie : début requis, fin facultative (exclue). */
    public record Periode(Optional<LocalDate> debut, Optional<LocalDate> fin) {
    }
}
