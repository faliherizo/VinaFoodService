package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.util.Objects;
import java.util.UUID;

/**
 * Liste de prix reçue par un connecteur, remise à la tarification (port {@code CibleListesPrix}) : fournisseur, liste tirée et auteur du
 * chargement (l'administrateur qui l'a demandé, ou le compte de service du connecteur).
 */
public record ListePrixRecueVue(UUID fournisseur, ListePrixTireeVue liste, Acteur auteur) {

    public ListePrixRecueVue {
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(liste, "liste");
        Objects.requireNonNull(auteur, "auteur");
    }
}
