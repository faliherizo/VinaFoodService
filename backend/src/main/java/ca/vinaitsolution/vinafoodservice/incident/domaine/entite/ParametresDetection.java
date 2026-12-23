package ca.vinaitsolution.vinafoodservice.incident.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Règles de détection d'accès anormaux du tenant (ADR 0196, ADR 0005) : une par genre d'activité surveillée, versionnées (ADR 0040).
 * Sans réglage enregistré, le tenant a les règles de la plateforme, à la version 0.
 */
public final class ParametresDetection {

    private final LocataireId locataire;
    private Reglages reglages;
    private Revision revision;

    /** Règle des échecs d'authentification et règle des exports. */
    public record Reglages(RegleDetection echecsAuthentification, RegleDetection exports) {

        public Reglages {
            Objects.requireNonNull(echecsAuthentification, "echecsAuthentification");
            Objects.requireNonNull(exports, "exports");
        }

        /** Règle du genre d'activité. */
        public RegleDetection regle(ActiviteAccesConsignee.Genre genre) {
            return switch (genre) {
                case ECHEC_AUTHENTIFICATION -> echecsAuthentification;
                case EXPORT -> exports;
            };
        }
    }

    public ParametresDetection(LocataireId locataire, Reglages reglages, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.reglages = Objects.requireNonNull(reglages, "reglages");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    /** Règles de la plateforme, jamais enregistrées par ce tenant. */
    public static ParametresDetection parDefaut(LocataireId locataire, Reglages plateforme) {
        return new ParametresDetection(locataire, plateforme, new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace les règles sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(Reglages nouveaux, Modification modification) {
        Objects.requireNonNull(nouveaux, "nouveaux");
        revision = revision.succeder(modification);
        reglages = nouveaux;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Reglages reglages() {
        return reglages;
    }

    public Revision revision() {
        return revision;
    }
}
