package ca.vinaitsolution.vinafoodservice.organisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationRefusee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeAffectation;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Affectation d'un prestataire à un site pour une période ; elle se termine une seule fois, après son début. */
public record AffectationSite(AffectationId id, LocataireId locataire, PartenaireId partenaire, InstallationId installation,
                              PeriodeAffectation periode) {

    public AffectationSite {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(partenaire, "partenaire");
        Objects.requireNonNull(installation, "installation");
        Objects.requireNonNull(periode, "periode");
    }

    /** Dernier jour exclu : le prestataire dessert le site jusqu'à la veille de {@code fin}. */
    public AffectationSite terminer(LocalDate fin) {
        if (!periode.estOuverte()) {
            throw new AffectationRefusee(AffectationRefusee.TERMINEE);
        }
        if (!fin.isAfter(periode.debut())) {
            throw new AffectationRefusee(AffectationRefusee.FIN_INVALIDE);
        }
        return new AffectationSite(id, locataire, partenaire, installation, new PeriodeAffectation(periode.debut(), Optional.of(fin)));
    }
}
