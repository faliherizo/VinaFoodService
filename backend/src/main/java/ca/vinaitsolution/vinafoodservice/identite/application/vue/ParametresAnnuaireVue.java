package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.Optional;

/**
 * Annuaire de l'organisme tel que l'administration le lit : jamais le secret du compte de service, seulement s'il est fourni au coffre.
 * Champs absents tant que l'annuaire n'est pas configuré.
 */
public record ParametresAnnuaireVue(boolean estActif, Optional<Champs> champs, boolean secretServiceConfigure, long version) {

    /** Valeurs saisies, sous leur forme normalisée. */
    public record Champs(String url, String baseRecherche, String attributIdentifiant, String baseGroupes, String compteService,
                         String certificatAutorite) {
    }
}
