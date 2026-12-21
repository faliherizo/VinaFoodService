package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;

import java.util.List;

/**
 * Port publié par le module integration (VF-29, ADR 0136) et implémenté par chaque module qui accepte une reprise de ses données
 * (catalogue, tarification, recette, inventaire) : le module cible valide les lignes et les écrit par ses propres commandes,
 * jamais integration par ses tables. Un nouveau type de données s'ajoute par une nouvelle implémentation (ouvert/fermé).
 * <p>
 * Contrat commun aux implémentations (suites de contrat) : un verdict par ligne reçue, dans l'ordre ; {@link #valider} n'écrit
 * rien ; {@link #appliquer} revalide, puis écrit chaque ligne valide dont la clé naturelle n'existe pas encore (appliquée) et
 * laisse les autres (déjà présente) : rejouer les mêmes lignes ne duplique rien. Une écriture refusée par le module cible lève son
 * exception et annule toute la transaction du lot.
 */
public interface CibleReprise {

    GabaritRepriseVue gabarit();

    /**
     * Verdicts à appliquer, déjà présente ou rejetée ; aucune écriture.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur l'option du lot que la cible refuse
     *                                                                                      (le lot n'est alors pas conservé)
     */
    List<VerdictRepriseVue> valider(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options);

    /** Verdicts appliquée, déjà présente ou rejetée ; écrit par les commandes du module cible, dans la transaction de l'appelant. */
    List<VerdictRepriseVue> appliquer(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options, Acteur auteur);
}
