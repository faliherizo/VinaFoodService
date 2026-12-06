package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Seuils d'alerte de la consommation des budgets, donnée du tenant versionnée (ADR 0005, 0040, 0159). Jamais enregistrés : 5 % et 10 %,
 * version 0.
 */
public final class ParametresBudget {

    private final LocataireId locataire;
    private SeuilsBudget seuils;
    private Revision revision;

    public ParametresBudget(LocataireId locataire, SeuilsBudget seuils, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.seuils = Objects.requireNonNull(seuils, "seuils");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresBudget parDefaut(LocataireId locataire) {
        return new ParametresBudget(locataire, SeuilsBudget.PAR_DEFAUT, new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace les seuils sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(SeuilsBudget nouveaux, Modification modification) {
        revision = revision.succeder(modification);
        seuils = Objects.requireNonNull(nouveaux, "nouveaux");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public SeuilsBudget seuils() {
        return seuils;
    }

    public Revision revision() {
        return revision;
    }
}
