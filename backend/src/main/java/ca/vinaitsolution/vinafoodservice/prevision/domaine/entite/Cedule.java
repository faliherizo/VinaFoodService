package ca.vinaitsolution.vinafoodservice.prevision.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CeduleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Rotation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Cédule d'un contingent sur un site (VF-07a, CA-2 à CA-4) : sa rotation, à partir d'une première arrivée. Elle ne se modifie
 * pas : une cédule postérieure du même contingent sur le même site la remplace à partir de sa propre première arrivée.
 */
public record Cedule(CeduleId id, LocataireId locataire, Affectation affectation, Rotation rotation, LocalDate premiereArrivee) {

    /** Le contingent et le site de la cédule. */
    public record Affectation(ContingentId contingent, SiteId site) {

        public Affectation {
            Objects.requireNonNull(contingent, "contingent");
            Objects.requireNonNull(site, "site");
        }
    }

    public Cedule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(affectation, "affectation");
        Objects.requireNonNull(rotation, "rotation");
        Objects.requireNonNull(premiereArrivee, "premiereArrivee");
    }

    public ContingentId contingent() {
        return affectation.contingent();
    }

    public SiteId site() {
        return affectation.site();
    }

    /** Commencée ce jour ou avant. */
    public boolean estCommenceeLe(LocalDate jour) {
        return !premiereArrivee.isAfter(jour);
    }

    public boolean estPresentLe(LocalDate jour) {
        return rotation.estPresent(premiereArrivee, jour);
    }
}
