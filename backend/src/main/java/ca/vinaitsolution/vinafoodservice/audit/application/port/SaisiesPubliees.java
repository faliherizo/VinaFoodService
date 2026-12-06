package ca.vinaitsolution.vinafoodservice.audit.application.port;

import ca.vinaitsolution.vinafoodservice.audit.application.vue.SaisiePublieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Port publié aux autres modules (VF-31, détection d'anomalies EF-63) : les saisies tracées d'un site sur une fenêtre d'instants,
 * de la plus ancienne à la plus récente. Site en texte : aucun type du domaine de l'audit ne traverse la frontière ; un site inconnu,
 * mal formé ou d'un autre tenant ne rend rien. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface SaisiesPubliees {

    /** Saisies rendues au plus par lecture. */
    int SAISIES_MAX = 5_000;

    /** @throws IllegalArgumentException au-delà de {@value #SAISIES_MAX} saisies (jamais une lecture tronquée) */
    @LectureComposeeBornee(borne = "≤ 5 000 saisies d'un site")
    List<SaisiePublieeVue> saisies(LocataireId locataire, Fenetre fenetre);

    /** Site (UUID textuel) et instants, du premier inclus au dernier exclu. */
    record Fenetre(String site, Instant depuis, Instant jusqua) {

        public Fenetre {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(depuis, "depuis");
            Objects.requireNonNull(jusqua, "jusqua");
        }
    }
}
