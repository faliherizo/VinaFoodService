package ca.vinaitsolution.vinafoodservice.configuration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;

import java.util.Optional;

/** Tableau de bord du tenant : une composition par tenant, remplacée à chaque définition. */
public interface TableauDeBordRepository {

    Optional<TableauDeBord> charger(LocataireId locataire);

    void enregistrer(TableauDeBord tableau);
}
