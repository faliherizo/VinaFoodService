package ca.vinaitsolution.vinafoodservice.prevision.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreHistorique;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumObservations;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de prévision du tenant (VF-16, CA-10 ; ADR 0104) : la stratégie choisie et ses réglages, versionnés (ADR 0040).
 * Sans paramètres enregistrés, le tenant a ceux {@linkplain #parDefaut(LocataireId) par défaut}, à la version 0.
 */
public final class ParametresPrevision {

    static final String MINIMUM_SUPERIEUR = "prevision.parametres.minimum-superieur-fenetre";
    static final int FENETRE_DEFAUT = 28;
    static final int MINIMUM_DEFAUT = 5;

    private final LocataireId locataire;
    private Reglage reglage;
    private Revision revision;

    /** Stratégie, fenêtre d'historique et minimum d'observations ; le minimum ne dépasse pas la fenêtre. */
    public record Reglage(CodeStrategie strategie, FenetreHistorique fenetre, MinimumObservations minimum) {

        public Reglage {
            Objects.requireNonNull(strategie, "strategie");
            Objects.requireNonNull(fenetre, "fenetre");
            Objects.requireNonNull(minimum, "minimum");
            if (minimum.valeur() > fenetre.valeur()) {
                throw ValidationEchouee.surLeChamp("minimumObservations", MINIMUM_SUPERIEUR);
            }
        }
    }

    public ParametresPrevision(LocataireId locataire, Reglage reglage, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.reglage = Objects.requireNonNull(reglage, "reglage");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresPrevision parDefaut(LocataireId locataire) {
        return new ParametresPrevision(locataire, new Reglage(CodeStrategie.CORRECTION_ECARTS,
                new FenetreHistorique(FENETRE_DEFAUT), new MinimumObservations(MINIMUM_DEFAUT)),
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace le réglage sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(Reglage nouveau, Modification modification) {
        revision = revision.succeder(modification);
        reglage = Objects.requireNonNull(nouveau, "nouveau");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Reglage reglage() {
        return reglage;
    }

    public Revision revision() {
        return revision;
    }
}
