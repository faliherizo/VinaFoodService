package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;

import java.util.Optional;

/** Lots de reprise du tenant (agrégat complet : fichier et verdicts de ses lignes). */
public interface LotRepriseRepository {

    /** Numéro que portera le prochain lot du tenant : le plus grand attribué, plus un. */
    int prochainNumero(LocataireId locataire);

    void ajouter(LotReprise lot);

    /**
     * Lot relu et verrouillé jusqu'à la fin de la transaction : deux applications du même lot se succèdent. Vide s'il est inconnu
     * ou d'un autre tenant.
     */
    Optional<LotReprise> verrouiller(LocataireId locataire, LotRepriseId lot);

    /**
     * Enregistre le lot appliqué si sa version courante est encore {@code versionLue} (ADR 0040).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre écriture l'a devancée
     */
    void mettreAJour(LotReprise lot, VersionAgregat versionLue);
}
