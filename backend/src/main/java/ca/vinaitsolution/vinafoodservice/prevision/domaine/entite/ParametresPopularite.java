package ca.vinaitsolution.vinafoodservice.prevision.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategiePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EcartSaison;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetrePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumPopularite;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de la popularité du tenant (VF-17 ; ADR 0104, 0126) : la stratégie et ses réglages, versionnés (ADR 0040). Sans
 * paramètres enregistrés, le tenant a ceux {@linkplain #parDefaut(LocataireId) par défaut}, à la version 0.
 */
public final class ParametresPopularite {

    static final int FENETRE_DEFAUT = 365;
    static final int SAISON_DEFAUT = 45;
    static final int MINIMUM_DEFAUT = 5;

    private final LocataireId locataire;
    private Reglage reglage;
    private Revision revision;

    /** Stratégie, fenêtre d'historique, demi-largeur de la saison et minimum d'observations. */
    public record Reglage(CodeStrategiePopularite strategie, FenetrePopularite fenetre, EcartSaison saison, MinimumPopularite minimum) {

        public Reglage {
            Objects.requireNonNull(strategie, "strategie");
            Objects.requireNonNull(fenetre, "fenetre");
            Objects.requireNonNull(saison, "saison");
            Objects.requireNonNull(minimum, "minimum");
        }
    }

    public ParametresPopularite(LocataireId locataire, Reglage reglage, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.reglage = Objects.requireNonNull(reglage, "reglage");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresPopularite parDefaut(LocataireId locataire) {
        return new ParametresPopularite(locataire, new Reglage(CodeStrategiePopularite.PARTS_OBSERVEES,
                new FenetrePopularite(FENETRE_DEFAUT), new EcartSaison(SAISON_DEFAUT), new MinimumPopularite(MINIMUM_DEFAUT)),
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
