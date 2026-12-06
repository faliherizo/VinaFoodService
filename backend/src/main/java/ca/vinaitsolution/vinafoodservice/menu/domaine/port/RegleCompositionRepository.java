package ca.vinaitsolution.vinafoodservice.menu.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;

import java.util.Optional;

/** Règles de composition du tenant, versionnées (ADR 0040). */
public interface RegleCompositionRepository {

    /**
     * Ajoute la règle si le tenant en compte moins de {@value RegleComposition#PLAFOND} : le compte et l'insertion forment une seule
     * opération atomique (deux créations simultanées ne dépassent jamais le plafond).
     *
     * @throws ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondReglesAtteint si le plafond est atteint
     */
    void ajouter(RegleComposition regle);

    /** Vide pour une règle inconnue ou d'un autre tenant. */
    Optional<RegleComposition> charger(LocataireId locataire, RegleId regle);

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    void enregistrer(RegleComposition regle, VersionAgregat versionLue);
}
