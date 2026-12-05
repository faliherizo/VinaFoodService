package ca.vinaitsolution.vinafoodservice.cout.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Bornes d'intervalle de coût d'un type de plat du tenant (EF-12), versionnées (ADR 0040). Un type de plat jamais borné est à la
 * version 0 et n'est pas classé.
 */
public record BornesIntervalle(LocataireId locataire, TypePlatId typePlat, Bornes bornes, Revision revision) {

    private static final Revision JAMAIS_BORNE = new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH);

    public BornesIntervalle {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(typePlat, "typePlat");
        Objects.requireNonNull(bornes, "bornes");
        Objects.requireNonNull(revision, "revision");
    }

    /**
     * Premières bornes d'un type de plat.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si {@code modification.versionLue()}
     *         n'est pas 0
     */
    public static BornesIntervalle definir(LocataireId locataire, TypePlatId typePlat, Bornes bornes, Modification modification) {
        return new BornesIntervalle(locataire, typePlat, bornes, JAMAIS_BORNE.succeder(modification));
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    public BornesIntervalle remplacer(Bornes nouvelles, Modification modification) {
        return new BornesIntervalle(locataire, typePlat, nouvelles, revision.succeder(modification));
    }
}
