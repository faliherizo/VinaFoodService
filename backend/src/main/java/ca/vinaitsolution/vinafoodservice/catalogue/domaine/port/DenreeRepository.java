package ca.vinaitsolution.vinafoodservice.catalogue.domaine.port;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/** Denrées du catalogue du tenant (agrégat complet : allergènes, valeurs nutritives, conversions, articles). */
public interface DenreeRepository {

    /**
     * @throws ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CodeDenreeDejaUtilise si le code est déjà pris dans le
     *                                                                                             tenant
     */
    void ajouter(Denree denree);

    /** Vide pour une denrée inconnue ou d'un autre tenant. */
    Optional<Denree> charger(LocataireId locataire, DenreeId denree);

    /**
     * Enregistre la denrée si sa version courante est encore {@code versionLue} (ADR 0040) ; l'écriture est conditionnelle en base.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre écriture l'a devancée
     * @throws ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CodeDenreeDejaUtilise  code déjà pris
     * @throws ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleDejaReference   produit du fournisseur déjà
     *                                                                                             référencé par une autre denrée
     */
    void mettreAJour(Denree denree, VersionAgregat versionLue);
}
