package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres du contrôle des prix facturés, donnée du tenant versionnée (ADR 0005, 0040, 0147, 0174) : tolérance d'écart, seuil de
 * double contrôle des demandes et qui peut répondre aux demandes émises. Sans paramètres enregistrés : aucune tolérance, aucun seuil,
 * l'acheteur comme le fournisseur répondent, version 0.
 */
public final class ParametresControle {

    private final LocataireId locataire;
    private Reglages reglages;
    private Revision revision;

    /** Tolérance d'écart, seuil de double contrôle et canaux de réponse admis. */
    public record Reglages(ToleranceEcart tolerance, SeuilDoubleControle seuil, ReponseDemandes reponseDemandes) {

        public Reglages {
            Objects.requireNonNull(tolerance, "tolerance");
            Objects.requireNonNull(seuil, "seuil");
            Objects.requireNonNull(reponseDemandes, "reponseDemandes");
        }
    }

    public ParametresControle(LocataireId locataire, Reglages reglages, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.reglages = Objects.requireNonNull(reglages, "reglages");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresControle parDefaut(LocataireId locataire) {
        return new ParametresControle(locataire, new Reglages(ToleranceEcart.AUCUNE, SeuilDoubleControle.AUCUN, ReponseDemandes.PAR_DEFAUT),
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace les réglages sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(Reglages nouveaux, Modification modification) {
        revision = revision.succeder(modification);
        reglages = Objects.requireNonNull(nouveaux, "nouveaux");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public ToleranceEcart tolerance() {
        return reglages.tolerance();
    }

    public SeuilDoubleControle seuil() {
        return reglages.seuil();
    }

    public ReponseDemandes reponseDemandes() {
        return reglages.reponseDemandes();
    }

    public Revision revision() {
        return revision;
    }
}
