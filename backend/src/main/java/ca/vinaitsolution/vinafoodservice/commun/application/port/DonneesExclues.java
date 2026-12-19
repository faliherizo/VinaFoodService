package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Données des repas exclues des calculs par le traitement d'une anomalie (EF-63, VF-39, ADR 0167), publiées par le pilotage : la
 * prévision des présences, la popularité, les quantités recommandées et les rapports de coûts les écartent. Le port vit dans le noyau
 * partagé parce que le pilotage lit déjà ces modules : un port qu'ils posséderaient ferait un cycle. Aucune portée d'utilisateur n'est
 * appliquée : le lecteur ne demande que les sites de la sienne.
 */
public interface DonneesExclues {

    int SITES_MAX = 200;
    int JOURS_MAX = 1_100;
    /** Données exclues rendues au plus par lecture. */
    int EXCLUSIONS_MAX = 20_000;

    /**
     * Données exclues des sites et des jours demandés, la dernière décision de chaque anomalie faisant foi.
     *
     * @throws IllegalArgumentException au-delà de {@value #EXCLUSIONS_MAX} données (jamais une lecture tronquée)
     */
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 1 100 jours ; ≤ 20 000 données exclues")
    List<DonneeExclueVue> exclues(LocataireId locataire, Demande demande);

    /** Sites et jours lus, bornes incluses. */
    record Demande(Set<UUID> sites, LocalDate du, LocalDate au) {

        public Demande {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
            if (sites.size() > SITES_MAX || au.isBefore(du) || ChronoUnit.DAYS.between(du, au) >= JOURS_MAX) {
                throw new IllegalArgumentException("Demande de données exclues hors bornes : " + sites.size() + " sites, " + du + ".." + au);
            }
        }
    }
}
