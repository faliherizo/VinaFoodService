package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres financiers du tenant (VF-23 ; référentiels dynamiques §4) : seuil d'approbation des transferts et devise de tenue des
 * budgets et du journal (VF-44, ADR 0172), versionnés (ADR 0040). Sans paramètres enregistrés, aucun seuil, le dollar canadien, à la
 * version 0. La devise de tenue est figée dès que le tenant a un budget ou une écriture : la changer mêlerait deux devises.
 */
public final class ParametresFinance {

    public static final String DEVISE_FIGEE = "finance.devise.tenue-figee";

    private final LocataireId locataire;
    private SeuilApprobation seuil;
    private Devise deviseTenue;
    private Revision revision;

    public ParametresFinance(LocataireId locataire, SeuilApprobation seuil, Devise deviseTenue, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.seuil = Objects.requireNonNull(seuil, "seuil");
        this.deviseTenue = Objects.requireNonNull(deviseTenue, "deviseTenue");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresFinance parDefaut(LocataireId locataire) {
        return new ParametresFinance(locataire, SeuilApprobation.AUCUN, Devise.CAD,
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace le seuil sur la version lue ; la devise de tenue est gardée.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(SeuilApprobation nouveau, Modification modification) {
        remplacer(new Reglages(nouveau, deviseTenue), false, modification);
    }

    /**
     * Remplace le seuil et la devise de tenue sur la version lue.
     *
     * @param aDesPieces vrai si le tenant a déjà un budget ou une écriture : la devise de tenue ne peut plus changer
     * @throws ValidationEchouee sur {@code deviseTenue} si elle change alors que le tenant a des pièces
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(Reglages nouveaux, boolean aDesPieces, Modification modification) {
        Objects.requireNonNull(nouveaux, "nouveaux");
        if (aDesPieces && !nouveaux.deviseTenue().equals(deviseTenue)) {
            throw ValidationEchouee.surLeChamp("deviseTenue", DEVISE_FIGEE);
        }
        revision = revision.succeder(modification);
        seuil = nouveaux.seuil();
        deviseTenue = nouveaux.deviseTenue();
    }

    /** Seuil d'approbation et devise de tenue. */
    public record Reglages(SeuilApprobation seuil, Devise deviseTenue) {

        public Reglages {
            Objects.requireNonNull(seuil, "seuil");
            Objects.requireNonNull(deviseTenue, "deviseTenue");
        }
    }

    public LocataireId locataire() {
        return locataire;
    }

    public SeuilApprobation seuil() {
        return seuil;
    }

    public Devise deviseTenue() {
        return deviseTenue;
    }

    public Revision revision() {
        return revision;
    }
}
