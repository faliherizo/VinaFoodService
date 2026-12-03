package ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.DateEffetInvalide;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurDejaSuspendue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurNonSuspendue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurRetiree;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Disponibilite;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.OrdreAffichage;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.PeriodeEffet;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Valeur d'un catalogue. Invariants : jamais supprimée (les résultats calculés la référencent), retirée une seule fois et
 * jamais avant son entrée en vigueur ; suspendue et réactivée tant qu'elle n'est pas retirée (MT-04 bis) ; seule une valeur en
 * vigueur et non suspendue peut devenir la cible d'une correspondance.
 */
public final class ValeurCatalogue {

    public static final String CIBLE_INVALIDE = "referentiel.correspondance.cible-invalide";

    /** Ce qui se modifie sans changer l'identité de la valeur : libellés et rang d'affichage. */
    public record Presentation(Libelles libelles, OrdreAffichage ordre) {

        public Presentation {
            Objects.requireNonNull(libelles, "libelles");
            Objects.requireNonNull(ordre, "ordre");
        }
    }

    /** Ce qui ne change jamais : la valeur, son tenant, son catalogue et son code. */
    public record Identite(ValeurCatalogueId id, LocataireId locataire, CatalogueId catalogue, CodeValeur code) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(catalogue, "catalogue");
            Objects.requireNonNull(code, "code");
        }
    }

    private final Identite identite;
    private Presentation presentation;
    private PeriodeEffet periode;
    private Disponibilite disponibilite;

    public ValeurCatalogue(Identite identite, Presentation presentation, PeriodeEffet periode, Disponibilite disponibilite) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.presentation = Objects.requireNonNull(presentation, "presentation");
        this.periode = Objects.requireNonNull(periode, "periode");
        this.disponibilite = Objects.requireNonNull(disponibilite, "disponibilite");
    }

    public void modifier(Presentation nouvelle) {
        presentation = Objects.requireNonNull(nouvelle, "nouvelle");
    }

    public void retirer(LocalDate date) {
        exigerNonRetiree();
        if (date.isBefore(periode.effetDu())) {
            throw new DateEffetInvalide();
        }
        periode = periode.closeLe(date);
    }

    /** Une valeur retirée, même à une date future, ne se suspend pas : son retrait est déjà décidé. */
    public void suspendre() {
        exigerNonRetiree();
        if (estSuspendue()) {
            throw new ValeurDejaSuspendue();
        }
        disponibilite = Disponibilite.SUSPENDUE;
    }

    public void reactiver() {
        exigerNonRetiree();
        if (!estSuspendue()) {
            throw new ValeurNonSuspendue();
        }
        disponibilite = Disponibilite.PROPOSEE;
    }

    public boolean estSuspendue() {
        return disponibilite == Disponibilite.SUSPENDUE;
    }

    /**
     * @throws ValidationEchouee sur {@code valeurId} si la valeur est d'un autre catalogue, suspendue ou hors vigueur ce jour-là
     */
    public Correspondance correspondre(CorrespondanceId correspondance, CatalogueId catalogueAttendu,
                                       Correspondance.Origine origine, LocalDate effetDu) {
        if (!appartientA(catalogueAttendu) || estSuspendue() || !periode.estEnVigueurLe(effetDu)) {
            throw ValidationEchouee.surLeChamp("valeurId", CIBLE_INVALIDE);
        }
        return new Correspondance(new Correspondance.Identite(correspondance, identite.locataire(), identite.catalogue()),
                origine, identite.id(), PeriodeEffet.ouverteLe(effetDu));
    }

    public boolean appartientA(CatalogueId autre) {
        return identite.catalogue().equals(autre);
    }

    public Identite identite() {
        return identite;
    }

    public ValeurCatalogueId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public Presentation presentation() {
        return presentation;
    }

    public PeriodeEffet periode() {
        return periode;
    }

    public Disponibilite disponibilite() {
        return disponibilite;
    }

    private void exigerNonRetiree() {
        if (periode.estClose()) {
            throw new ValeurRetiree();
        }
    }
}
