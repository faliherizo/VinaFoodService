package ca.vinaitsolution.vinafoodservice.menu.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePartsEgales;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Stratégie du coût par convive retenue par le tenant (VF-89, ADR 0005, 0204), versionnée (ADR 0040) : un code parmi ceux que le
 * logiciel offre. Sans paramètre enregistré, le tenant a les parts égales, à la version 0.
 */
public record ParametresCoutConvive(LocataireId locataire, String strategie, Revision revision) {

    private static final Revision JAMAIS_FIXE = new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH);

    public ParametresCoutConvive {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(revision, "revision");
    }

    /** Paramètres d'un tenant qui n'a rien fixé : parts égales, version 0. */
    public static ParametresCoutConvive parDefaut(LocataireId locataire) {
        return new ParametresCoutConvive(locataire, PolitiqueCoutConvivePartsEgales.CODE, JAMAIS_FIXE);
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    public ParametresCoutConvive remplacer(String nouvelle, Modification modification) {
        return new ParametresCoutConvive(locataire, nouvelle, revision.succeder(modification));
    }
}
