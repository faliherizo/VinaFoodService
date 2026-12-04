package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneFichierVue;

import java.util.List;

/**
 * Port publié par le module integration (VF-03, ADR 0112) : un fichier reçu d'un partenaire est contrôlé ici, aux frontières, avant
 * qu'un module métier n'en interprète les valeurs. Le contenu est lu comme du texte, jamais évalué.
 */
public interface LectureFichiersTabulaires {

    /**
     * Lignes de données d'un fichier CSV dont l'en-tête porte exactement {@code colonnes} (casse et espaces ignorés), séparées par
     * {@code ;} ou {@code ,} ; au plus 1 Mio et 5 000 lignes de données.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur le champ {@code fichier} si le
     *                                                                                      fichier entier est refusé
     */
    List<LigneFichierVue> lireCsv(byte[] contenu, List<String> colonnes);
}
