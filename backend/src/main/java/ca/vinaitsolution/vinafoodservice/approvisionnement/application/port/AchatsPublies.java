package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AchatPublieVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par l'approvisionnement (VF-51, rapports d'achats EF-13 à EF-16) : les montants reçus des réceptions attestées livrées
 * sur une période, agrégés par site livré, fournisseur et denrée. Le montant d'un article est la quantité gardée du dernier constat
 * (livrée moins retournée) au prix de la réception — celui de la substitution s'il est donné, sinon le prix convenu —, comme
 * l'entrée en inventaire. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface AchatsPublies {

    /** Permission qui ouvre la lecture des achats d'un site (le lecteur la vérifie). */
    String PERMISSION_LECTURE = "approvisionnement.lire";

    /** Agrégats rendus au plus ; un de plus signale le dépassement (jamais une lecture tronquée en silence). */
    int ACHATS_MAX = 20_000;

    /** Agrégats triés par site, fournisseur puis denrée : au plus {@value #ACHATS_MAX} + 1. */
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée ; ≤ 20 000 agrégats (site, fournisseur, denrée) + 1")
    List<AchatPublieVue> achats(LocataireId locataire, Demande demande);

    /** Sites lus et jours de livraison, bornes incluses. */
    record Demande(Set<UUID> sites, LocalDate du, LocalDate au) {

        public Demande {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }
}
