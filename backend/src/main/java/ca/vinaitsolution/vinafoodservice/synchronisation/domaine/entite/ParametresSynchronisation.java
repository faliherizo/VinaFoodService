package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de la synchronisation du tenant (VF-40 ; référentiels dynamiques) : durée de vie hors ligne des données d'un site,
 * versionnée (ADR 0040). Sans paramètres enregistrés, le tenant a la {@linkplain DureeHorsLigne#PAR_DEFAUT durée par défaut}, à la
 * version 0.
 */
public final class ParametresSynchronisation {

    private final LocataireId locataire;
    private DureeHorsLigne duree;
    private Revision revision;

    public ParametresSynchronisation(LocataireId locataire, DureeHorsLigne duree, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.duree = Objects.requireNonNull(duree, "duree");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresSynchronisation parDefaut(LocataireId locataire) {
        return new ParametresSynchronisation(locataire, DureeHorsLigne.PAR_DEFAUT,
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace la durée sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(DureeHorsLigne nouvelle, Modification modification) {
        revision = revision.succeder(modification);
        duree = Objects.requireNonNull(nouvelle, "nouvelle");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public DureeHorsLigne duree() {
        return duree;
    }

    public Revision revision() {
        return revision;
    }
}
