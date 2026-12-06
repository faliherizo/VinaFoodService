package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres du contrôle des prix facturés, donnée du tenant versionnée (ADR 0005, 0040, 0147) : tolérance d'écart et seuil de double
 * contrôle des demandes. Sans paramètres enregistrés : aucune tolérance, aucun seuil, version 0.
 */
public final class ParametresControle {

    private final LocataireId locataire;
    private ToleranceEcart tolerance;
    private SeuilDoubleControle seuil;
    private Revision revision;

    public ParametresControle(LocataireId locataire, ToleranceEcart tolerance, SeuilDoubleControle seuil, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.tolerance = Objects.requireNonNull(tolerance, "tolerance");
        this.seuil = Objects.requireNonNull(seuil, "seuil");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresControle parDefaut(LocataireId locataire) {
        return new ParametresControle(locataire, ToleranceEcart.AUCUNE, SeuilDoubleControle.AUCUN,
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace la tolérance et le seuil sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(ToleranceEcart nouvelle, SeuilDoubleControle nouveau, Modification modification) {
        revision = revision.succeder(modification);
        tolerance = Objects.requireNonNull(nouvelle, "nouvelle");
        seuil = Objects.requireNonNull(nouveau, "nouveau");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public ToleranceEcart tolerance() {
        return tolerance;
    }

    public SeuilDoubleControle seuil() {
        return seuil;
    }

    public Revision revision() {
        return revision;
    }
}
