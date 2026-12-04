package ca.vinaitsolution.vinafoodservice.organisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationChevauchante;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationRefusee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NumeroExterne;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeAffectation;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Organisation partenaire du tenant : prestataire de services alimentaires ou fournisseur (ADR 0101). Invariants d'affectation :
 * seul un prestataire dessert des sites, à partir d'un jour où le site est actif, sans chevaucher ses affectations au même site.
 */
public record OrganisationPartenaire(PartenaireId id, LocataireId locataire, NaturePartenaire nature, Description description,
                                     Optional<NumeroExterne> numeroExterne) {

    public OrganisationPartenaire {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(numeroExterne, "numeroExterne");
    }

    /**
     * @param existantes affectations du partenaire à ce même site
     * @throws AffectationRefusee      fournisseur, site inactif au premier jour, ou affectation au-delà de la fermeture fixée
     * @throws AffectationChevauchante période commune avec une affectation existante
     */
    public AffectationSite affecter(AffectationId affectation, Installation site, PeriodeAffectation periode,
                                    List<AffectationSite> existantes) {
        if (!nature.dessertDesSites()) {
            throw new AffectationRefusee(AffectationRefusee.FOURNISSEUR);
        }
        if (!site.periode().estActiveLe(periode.debut())) {
            throw new AffectationRefusee(AffectationRefusee.SITE_INACTIF);
        }
        if (depasseLaFermeture(site, periode)) {
            throw new AffectationRefusee(AffectationRefusee.APRES_FERMETURE);
        }
        if (existantes.stream().anyMatch(existante -> existante.periode().chevauche(periode))) {
            throw new AffectationChevauchante();
        }
        return new AffectationSite(affectation, locataire, id, site.id(), periode);
    }

    /** Un site dont la fermeture est fixée n'accepte qu'une affectation terminée au plus tard ce jour-là (VF-01d). */
    private static boolean depasseLaFermeture(Installation site, PeriodeAffectation periode) {
        return site.periode().activeAu()
                .filter(fermeture -> periode.fin().map(fin -> fin.isAfter(fermeture)).orElse(true)).isPresent();
    }
}
