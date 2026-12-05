package ca.vinaitsolution.vinafoodservice.menu.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;

import java.util.List;
import java.util.Optional;

/** Règles de composition du tenant, versionnées (ADR 0040). */
public interface RegleCompositionRepository {

    void ajouter(RegleComposition regle);

    /** Vide pour une règle inconnue ou d'un autre tenant. */
    Optional<RegleComposition> charger(LocataireId locataire, RegleId regle);

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    void enregistrer(RegleComposition regle, VersionAgregat versionLue);

    /** Nombre de règles du tenant, actives ou non (plafond). */
    long nombre(LocataireId locataire);

    /** Règles actives du tenant (au plus le plafond). */
    List<RegleComposition> actives(LocataireId locataire);
}
