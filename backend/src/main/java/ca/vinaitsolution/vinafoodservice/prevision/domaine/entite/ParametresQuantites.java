package ca.vinaitsolution.vinafoodservice.prevision.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumQuantites;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres des quantités recommandées du tenant (VF-18 ; ADR 0104, 0138) : la stratégie, la fenêtre et le minimum de la
 * consommation observée, la déduction des surplus ; versionnés (ADR 0040). Sans paramètres enregistrés, le tenant a ceux
 * {@linkplain #parDefaut(LocataireId) par défaut}, à la version 0.
 */
public final class ParametresQuantites {

    static final int FENETRE_DEFAUT = 56;
    static final int MINIMUM_DEFAUT = 5;

    private final LocataireId locataire;
    private Reglage reglage;
    private Revision revision;

    /** Stratégie, fenêtre d'historique, minimum d'observations et déduction des surplus utilisables. */
    public record Reglage(CodeStrategieQuantites strategie, FenetreQuantites fenetre, MinimumQuantites minimum, boolean deduireSurplus) {

        public Reglage {
            Objects.requireNonNull(strategie, "strategie");
            Objects.requireNonNull(fenetre, "fenetre");
            Objects.requireNonNull(minimum, "minimum");
        }
    }

    public ParametresQuantites(LocataireId locataire, Reglage reglage, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.reglage = Objects.requireNonNull(reglage, "reglage");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresQuantites parDefaut(LocataireId locataire) {
        return new ParametresQuantites(locataire, new Reglage(CodeStrategieQuantites.CONSOMMATION_OBSERVEE,
                new FenetreQuantites(FENETRE_DEFAUT), new MinimumQuantites(MINIMUM_DEFAUT), false),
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
