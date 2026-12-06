package ca.vinaitsolution.vinafoodservice.catalogue.application.port;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par le catalogue (VF-04) : les denrées du tenant telles que les recettes les emploient — unité principale,
 * conversions (ADR 0108) et allergènes. Une denrée inconnue ou d'un autre tenant ne rend rien.
 */
public interface RepertoireDenrees {

    /**
     * Au plus {@value #IDENTIFIANTS_MAX} identifiants (une page de 100 recettes de 60 ingrédients) ; retirées comprises. Au-delà,
     * {@link ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.LectureDenreesTropVaste}.
     */
    int IDENTIFIANTS_MAX = 6_000;

    /** Nombre maximal de denrées proposées par {@link #rechercher}. */
    int PROPOSITIONS_MAX = 20;

    List<DenreeRepertorieeVue> denrees(LocataireId locataire, Set<UUID> identifiants);

    /**
     * Identifiants des denrées qui déclarent cet allergène, en présence {@code CONTIENT} ou {@code TRACES} ; au plus
     * {@value #IDENTIFIANTS_MAX}, sinon {@link ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.LectureDenreesTropVaste}
     * (jamais une liste tronquée).
     */
    Set<UUID> contenantAllergene(LocataireId locataire, String allergeneId);

    /**
     * Denrées désignées par leur code produit (VF-29, reprise des données), retirées comprises ; la casse est ignorée (un code est
     * conservé en majuscules). Au plus {@value #IDENTIFIANTS_MAX} codes, sinon
     * {@link ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.LectureDenreesTropVaste}. Un code inconnu ne rend rien.
     */
    List<DenreeRepertorieeVue> parCodes(LocataireId locataire, Set<String> codes);

    /** Denrées actives dont le nom ou le code contient le texte (sans casse), triées par nom ; au plus {@value #PROPOSITIONS_MAX}. */
    List<DenreeRepertorieeVue> rechercher(LocataireId locataire, String texte);
}
