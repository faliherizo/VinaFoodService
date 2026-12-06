package ca.vinaitsolution.vinafoodservice.audit.application.port;

import ca.vinaitsolution.vinafoodservice.audit.application.vue.SaisiePublieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Port publié aux autres modules (VF-31, détection d'anomalies EF-63) : les saisies tracées de plusieurs sites sur une fenêtre
 * d'instants, lues en une requête (VF-34b, ADR 0163) et regroupées par site, chacune de la plus ancienne à la plus récente. Sites en
 * texte : aucun type du domaine de l'audit ne traverse la frontière ; un site inconnu, mal formé ou d'un autre tenant ne rend rien.
 * Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface SaisiesPubliees {

    /** Saisies rendues au plus par site et par lecture. */
    int SAISIES_MAX = 5_000;

    /** @throws IllegalArgumentException au-delà de {@value #SAISIES_MAX} saisies d'un site (jamais une lecture tronquée) */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 5 000 saisies")
    Map<String, List<SaisiePublieeVue>> saisies(LocataireId locataire, Fenetre fenetre);

    /** Sites (UUID textuels) et instants, du premier inclus au dernier exclu. */
    record Fenetre(Set<String> sites, Instant depuis, Instant jusqua) {

        public Fenetre {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(depuis, "depuis");
            Objects.requireNonNull(jusqua, "jusqua");
        }
    }
}
