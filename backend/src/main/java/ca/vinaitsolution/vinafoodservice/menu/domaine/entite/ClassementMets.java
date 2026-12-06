package ca.vinaitsolution.vinafoodservice.menu.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Classement d'un mets par familles d'aliments (ADR 0119), tenu par le menu et versionné (ADR 0040). Un mets jamais classé est à la
 * version 0 et n'a aucune famille.
 */
public record ClassementMets(LocataireId locataire, RecetteId recette, FamillesDuMets familles, Revision revision) {

    private static final Revision JAMAIS_CLASSE = new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH);

    public ClassementMets {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(familles, "familles");
        Objects.requireNonNull(revision, "revision");
    }

    /** Classement d'un mets jamais classé : aucune famille, version 0. */
    public static ClassementMets jamaisClasse(LocataireId locataire, RecetteId recette) {
        return new ClassementMets(locataire, recette, FamillesDuMets.AUCUNE, JAMAIS_CLASSE);
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    public ClassementMets remplacer(FamillesDuMets nouvelles, Modification modification) {
        return new ClassementMets(locataire, recette, nouvelles, revision.succeder(modification));
    }
}
