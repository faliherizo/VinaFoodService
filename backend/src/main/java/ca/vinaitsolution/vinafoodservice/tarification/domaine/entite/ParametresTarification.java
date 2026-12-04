package ca.vinaitsolution.vinafoodservice.tarification.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de tarification du tenant (VF-03, CA-8) : le seuil de variation au-delà duquel un prix reste en quarantaine,
 * versionné (ADR 0040). Sans paramètres enregistrés, le tenant a ceux {@linkplain #parDefaut(LocataireId) par défaut}.
 */
public record ParametresTarification(LocataireId locataire, SeuilVariation seuil, Revision revision) {

    public ParametresTarification {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(seuil, "seuil");
        Objects.requireNonNull(revision, "revision");
    }

    public static ParametresTarification parDefaut(LocataireId locataire) {
        return new ParametresTarification(locataire, SeuilVariation.PAR_DEFAUT,
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    public ParametresTarification remplacer(SeuilVariation nouveau, Modification modification) {
        return new ParametresTarification(locataire, nouveau, revision.succeder(modification));
    }
}
