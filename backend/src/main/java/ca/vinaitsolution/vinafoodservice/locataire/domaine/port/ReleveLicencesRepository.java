package ca.vinaitsolution.vinafoodservice.locataire.domaine.port;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ReleveLicences;

/** Relevés des licences en ajout seul (ADR 0114) : aucune modification, aucune suppression. */
public interface ReleveLicencesRepository {

    /**
     * Ajoute le relevé s'il n'en existe aucun pour ce tenant et ce jour ; sinon n'écrit rien et laisse le premier intact.
     *
     * @return {@code true} si le relevé a été ajouté, {@code false} si le jour était déjà relevé
     */
    boolean ajouter(ReleveLicences releve);
}
