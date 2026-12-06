package ca.vinaitsolution.vinafoodservice.production.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SeuilEcart;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de production du tenant (VF-13 ; référentiels dynamiques §4) : seuil d'écart planifié / produit au-delà duquel un
 * motif est exigé, durée de conservation par défaut d'un surplus ; versionnés (ADR 0040). Sans paramètres enregistrés, le tenant a
 * ceux {@linkplain #parDefaut(LocataireId) par défaut}, à la version 0.
 */
public final class ParametresProduction {

    static final int SEUIL_DEFAUT = 10;
    static final int DUREE_DEFAUT = 2;

    private final LocataireId locataire;
    private Reglage reglage;
    private Revision revision;

    /** Seuil d'écart et durée de conservation. */
    public record Reglage(SeuilEcart seuil, DureeConservation conservation) {

        public Reglage {
            Objects.requireNonNull(seuil, "seuil");
            Objects.requireNonNull(conservation, "conservation");
        }
    }

    public ParametresProduction(LocataireId locataire, Reglage reglage, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.reglage = Objects.requireNonNull(reglage, "reglage");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresProduction parDefaut(LocataireId locataire) {
        return new ParametresProduction(locataire, new Reglage(new SeuilEcart(SEUIL_DEFAUT), new DureeConservation(DUREE_DEFAUT)),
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
