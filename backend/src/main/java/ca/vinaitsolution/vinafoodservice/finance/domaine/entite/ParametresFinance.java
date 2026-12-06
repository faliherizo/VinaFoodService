package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres financiers du tenant (VF-23 ; référentiels dynamiques §4) : seuil d'approbation des transferts, versionné (ADR 0040).
 * Sans paramètres enregistrés, aucun seuil, à la version 0.
 */
public final class ParametresFinance {

    private final LocataireId locataire;
    private SeuilApprobation seuil;
    private Revision revision;

    public ParametresFinance(LocataireId locataire, SeuilApprobation seuil, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.seuil = Objects.requireNonNull(seuil, "seuil");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresFinance parDefaut(LocataireId locataire) {
        return new ParametresFinance(locataire, SeuilApprobation.AUCUN,
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace le seuil sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(SeuilApprobation nouveau, Modification modification) {
        revision = revision.succeder(modification);
        seuil = Objects.requireNonNull(nouveau, "nouveau");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public SeuilApprobation seuil() {
        return seuil;
    }

    public Revision revision() {
        return revision;
    }
}
