package ca.vinaitsolution.vinafoodservice.locataire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Accès fonctionnel d'un tenant : modules désactivés (MT-10 a) et offre souscrite (MT-10 b). Un module absent de l'ensemble est
 * actif ; les données d'un module ne sont jamais touchées.
 */
public record ModulesLocataire(LocataireId locataire, Set<CodeModule> inactifs, Optional<OffreId> offre) {

    public ModulesLocataire {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(offre, "offre");
        inactifs = Set.copyOf(inactifs);
    }

    /** Tenant sans offre attribuée. */
    public ModulesLocataire(LocataireId locataire, Set<CodeModule> inactifs) {
        this(locataire, inactifs, Optional.empty());
    }

    public boolean estActif(CodeModule module) {
        return !inactifs.contains(module);
    }

    /** Mêmes modules désactivés que demandés, offre inchangée. */
    public ModulesLocataire avecInactifs(Set<CodeModule> nouveaux) {
        return new ModulesLocataire(locataire, nouveaux, offre);
    }

    /** Offre attribuée et modules de départ qu'elle impose (MT-10 b, règle 3). */
    public ModulesLocataire souscrire(OffreId nouvelle, Set<CodeModule> inactifsDeDepart) {
        return new ModulesLocataire(locataire, inactifsDeDepart, Optional.of(nouvelle));
    }
}
