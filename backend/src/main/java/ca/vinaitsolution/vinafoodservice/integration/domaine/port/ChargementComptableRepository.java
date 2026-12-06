package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FraicheurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;

import java.time.Instant;
import java.util.Optional;

/** Journal des chargements comptables et de leurs lignes en quarantaine, en ajout seul (VF-27, ADR 0161). */
public interface ChargementComptableRepository {

    void consigner(ChargementComptable chargement);

    /** Fin du dernier chargement réussi et du dernier échoué, toutes données confondues. */
    FraicheurComptable fraicheur(LocataireId locataire);

    /** Début du dernier chargement réussi de ces données : le suivant ne demande que ce qui a changé depuis. */
    Optional<Instant> dernierSucces(LocataireId locataire, TypeChargement type);
}
