package ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CorrespondanceRemplacee;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.DateEffetInvalide;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.PeriodeEffet;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.SystemeSource;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Traduction d'un code émis par un système source vers une valeur du catalogue (Q-34). Invariant : un remplacement ferme la
 * correspondance et en ouvre une nouvelle à la même date ; l'historique n'est jamais réécrit.
 */
public final class Correspondance {

    /** Code tel qu'émis, avec le système qui l'émet. */
    public record Origine(SystemeSource systeme, CodeSource code) {

        public Origine {
            Objects.requireNonNull(systeme, "systeme");
            Objects.requireNonNull(code, "code");
        }
    }

    /** La correspondance, son tenant et son catalogue. */
    public record Identite(CorrespondanceId id, LocataireId locataire, CatalogueId catalogue) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(catalogue, "catalogue");
        }
    }

    private final Identite identite;
    private final Origine origine;
    private final ValeurCatalogueId cible;
    private PeriodeEffet periode;

    public Correspondance(Identite identite, Origine origine, ValeurCatalogueId cible, PeriodeEffet periode) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.origine = Objects.requireNonNull(origine, "origine");
        this.cible = Objects.requireNonNull(cible, "cible");
        this.periode = Objects.requireNonNull(periode, "periode");
    }

    /** Ferme cette correspondance à {@code date} et rend celle qui la remplace, vers {@code nouvelleCible}. */
    public Correspondance remplacerPar(ValeurCatalogue nouvelleCible, CorrespondanceId remplacante, LocalDate date) {
        if (periode.estClose()) {
            throw new CorrespondanceRemplacee();
        }
        if (date.isBefore(periode.effetDu())) {
            throw new DateEffetInvalide();
        }
        Correspondance nouvelle = nouvelleCible.correspondre(remplacante, identite.catalogue(), origine, date);
        periode = periode.closeLe(date);
        return nouvelle;
    }

    public boolean appartientA(CatalogueId autre) {
        return identite.catalogue().equals(autre);
    }

    public Identite identite() {
        return identite;
    }

    public CorrespondanceId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public Origine origine() {
        return origine;
    }

    public ValeurCatalogueId cible() {
        return cible;
    }

    public PeriodeEffet periode() {
        return periode;
    }
}
