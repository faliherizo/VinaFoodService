package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.service.LecteurCsv;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ErreurLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneLue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VerdictLigne;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Passage entre le fichier d'un lot et son module cible : le fichier est contrôlé aux frontières selon le gabarit (en-tête fr-CA
 * ou en-CA), chaque ligne est remise au module cible, et ses verdicts reviennent en valeurs du domaine, un par ligne, dans l'ordre.
 */
public final class LectureLot {

    private LectureLot() {
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code fichier} si le fichier entier
     *                                                                                      est refusé
     */
    public static List<LigneRepriseVue> lignes(byte[] fichier, GabaritRepriseVue gabarit) {
        List<String> colonnes = gabarit.colonnes().stream().map(ColonneRepriseVue::nomFr).toList();
        return LecteurCsv.lireSelonEntetes(fichier, gabarit.entetes()).lignes().stream().map(ligne -> ligne(ligne, colonnes)).toList();
    }

    private static LigneRepriseVue ligne(LigneLue lue, List<String> colonnes) {
        Map<String, String> valeurs = new HashMap<>();
        for (int indice = 0; indice < lue.valeurs().size(); indice++) {
            valeurs.put(colonnes.get(indice), lue.valeurs().get(indice));
        }
        return new LigneRepriseVue(lue.numero(), valeurs, lue.erreur().map(LectureLot::erreur).stream().toList());
    }

    private static ErreurRepriseVue erreur(ErreurLecture erreur) {
        return new ErreurRepriseVue(erreur.colonne(), erreur.code());
    }

    /**
     * Verdicts du module cible en valeurs du domaine.
     *
     * @throws IllegalStateException si le module cible ne rend pas un verdict par ligne, dans l'ordre (contrat du port rompu)
     */
    public static List<VerdictLigne> verdicts(List<LigneRepriseVue> lignes, List<VerdictRepriseVue> rendus) {
        if (!rendus.stream().map(VerdictRepriseVue::numero).toList().equals(lignes.stream().map(LigneRepriseVue::numero).toList())) {
            throw new IllegalStateException("La cible de reprise doit rendre un verdict par ligne, dans l'ordre");
        }
        return rendus.stream().map(rendu -> new VerdictLigne(rendu.numero(), StatutLigneReprise.valueOf(rendu.statut().name()),
                rendu.cle(), rendu.erreurs().stream().map(erreur -> new ErreurLecture(erreur.colonne(), erreur.code())).toList()))
                .toList();
    }
}
