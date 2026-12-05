package ca.vinaitsolution.vinafoodservice.menu.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ClassementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Classements des mets par familles (ADR 0119), versionnés (ADR 0040). */
public interface ClassementMetsRepository {

    /** Vide : mets jamais classé. */
    Optional<ClassementMets> charger(LocataireId locataire, RecetteId recette);

    /**
     * Enregistre le classement si la version en base (0 s'il n'y en a pas) est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon
     */
    void enregistrer(ClassementMets classement, VersionAgregat versionLue);

    /** Classements de ces mets (au plus 500) ; un mets jamais classé est absent. */
    Map<RecetteId, ClassementMets> classements(LocataireId locataire, Set<RecetteId> recettes);
}
