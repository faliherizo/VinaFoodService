package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ReleveLicencesLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.ReleveLicencesDepot;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** Lecture filtrée et paginée des relevés (ADR 0114), dans la portée du tenant lu : la RLS du tenant filtre chaque ligne. */
@Repository
public class ReleveLicencesLectureAdaptateur implements ReleveLicencesLecture {

    /**
     * Bornes d'un intervalle ouvert : premier et dernier jours que toute base sait représenter. Un paramètre de date nul n'a pas de type
     * pour PostgreSQL, qui refuse « {@code :du is null or …} » comme sa conversion.
     */
    private static final LocalDate PREMIER_JOUR = LocalDate.of(1, 1, 1);
    private static final LocalDate DERNIER_JOUR = LocalDate.of(9999, 12, 31);

    private final ReleveLicencesDepot depot;
    private final PorteeLocataire portee;

    public ReleveLicencesLectureAdaptateur(ReleveLicencesDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReleveLicencesVue> releves(LocataireId locataire, IntervalleReleves intervalle, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<ReleveLicencesVue> lue = depot.releves(locataire.valeur(), intervalle.du().orElse(PREMIER_JOUR),
                intervalle.au().orElse(DERNIER_JOUR), PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(lue.getContent(), pagination.page(), pagination.taille(), lue.getTotalElements());
    }
}
