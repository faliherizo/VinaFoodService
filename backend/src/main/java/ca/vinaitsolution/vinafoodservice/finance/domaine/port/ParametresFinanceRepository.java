package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;

import java.util.Optional;

/** Paramètres financiers du tenant, versionnés (ADR 0040). */
public interface ParametresFinanceRepository {

    Optional<ParametresFinance> charger(LocataireId locataire);

    /**
     * Écrit les paramètres à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresFinance parametres, VersionAgregat versionLue);
}
