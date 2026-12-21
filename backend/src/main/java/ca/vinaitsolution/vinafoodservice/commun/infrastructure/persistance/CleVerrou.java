package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/**
 * Clé d'un {@link VerrouTransactionnel}, toujours propre à un tenant. Son texte ne change pas d'une version à l'autre de l'API :
 * deux versions en service pendant un déploiement progressif doivent se bloquer l'une l'autre.
 */
public record CleVerrou(String valeur) {

    /** Une clé par tenant et par usage. */
    public static CleVerrou duTenant(String usage, LocataireId locataire) {
        return new CleVerrou(usage + ":" + locataire.valeur());
    }

    /** Une clé par objet du tenant (site, commande, facture…) et par usage. */
    public static CleVerrou deLObjet(String usage, LocataireId locataire, UUID objet) {
        return new CleVerrou(usage + ":" + locataire.valeur() + ":" + objet);
    }
}
