package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.List;

/** Ligne du rapport d'un lot : numéro dans le fichier, statut, clé naturelle et erreurs. */
public record LigneLotVue(int numero, String statut, String cle, List<ErreurLigneLotVue> erreurs) {

    public LigneLotVue {
        erreurs = List.copyOf(erreurs);
    }
}
