package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CompteursLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurLigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LotRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.RapportLotVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ErreurLigneLotJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.LigneLotJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.LotRepriseJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Projections des lots de reprise en JPQL paramétré, dans la portée du tenant : la liste ne lit jamais le fichier déposé ; les
 * erreurs d'une page de lignes se lisent en une requête.
 */
@Component
public class LotRepriseLectureAdaptateur implements LotRepriseLecture {

    private static final String LOTS = "select l from LotRepriseJpa l where l.locataireId = :locataire order by l.numero desc";
    private static final String NOMBRE_LOTS = "select count(l) from LotRepriseJpa l where l.locataireId = :locataire";
    private static final String LIGNES = """
            select l from LigneLotJpa l where l.locataireId = :locataire and l.lotId = :lot
              and (:tous = true or l.statut = :statut) order by l.numero
            """;
    private static final String NOMBRE_LIGNES = """
            select count(l) from LigneLotJpa l where l.locataireId = :locataire and l.lotId = :lot
              and (:tous = true or l.statut = :statut)
            """;
    private static final String ERREURS = """
            select e from ErreurLigneLotJpa e where e.locataireId = :locataire and e.lotId = :lot and e.numero in :numeros
            order by e.numero, e.rang
            """;

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public LotRepriseLectureAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LotRepriseVue> lots(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        List<LotRepriseVue> lots = entites.createQuery(LOTS, LotRepriseJpa.class).setParameter("locataire", locataire.valeur())
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList().stream()
                .map(LotRepriseLectureAdaptateur::vue).toList();
        long total = entites.createQuery(NOMBRE_LOTS, Long.class).setParameter("locataire", locataire.valeur()).getSingleResult();
        return new Page<>(lots, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LotRepriseVue> lot(LocataireId locataire, LotRepriseId lot) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(LotRepriseJpa.class, new LotRepriseJpa.Cle(locataire.valeur(), lot.valeur())))
                .map(LotRepriseLectureAdaptateur::vue);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LigneLotVue> lignes(LocataireId locataire, LotRepriseId lot, Optional<StatutLigneReprise> statut,
                                    Pagination pagination) {
        portee.appliquer(locataire);
        List<LigneLotJpa> lignes = filtre(parametres(entites.createQuery(LIGNES, LigneLotJpa.class), locataire, lot), statut)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        long total = filtre(parametres(entites.createQuery(NOMBRE_LIGNES, Long.class), locataire, lot), statut).getSingleResult();
        return new Page<>(avecErreurs(locataire, lot, lignes), pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RapportLotVue> rapport(LocataireId locataire, LotRepriseId lot) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(LotRepriseJpa.class, new LotRepriseJpa.Cle(locataire.valeur(), lot.valeur())))
                .map(trouve -> new RapportLotVue(trouve.demande().numero(), trouve.demande().type(), avecErreurs(locataire, lot,
                        filtre(parametres(entites.createQuery(LIGNES, LigneLotJpa.class), locataire, lot),
                                Optional.empty()).getResultList())));
    }

    private List<LigneLotVue> avecErreurs(LocataireId locataire, LotRepriseId lot, List<LigneLotJpa> lignes) {
        if (lignes.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<ErreurLigneLotVue>> erreurs = parametres(entites.createQuery(ERREURS, ErreurLigneLotJpa.class), locataire, lot)
                .setParameter("numeros", lignes.stream().map(LigneLotJpa::numero).toList()).getResultList().stream()
                .collect(Collectors.groupingBy(ErreurLigneLotJpa::numero, Collectors.mapping(
                        erreur -> new ErreurLigneLotVue(erreur.colonne(), erreur.code()), Collectors.toList())));
        return lignes.stream().map(ligne -> new LigneLotVue(ligne.numero(), ligne.statut(), ligne.cle(),
                erreurs.getOrDefault(ligne.numero(), List.of()))).toList();
    }

    private static <T> TypedQuery<T> parametres(TypedQuery<T> requete, LocataireId locataire, LotRepriseId lot) {
        return requete.setParameter("locataire", locataire.valeur()).setParameter("lot", lot.valeur());
    }

    private static <T> TypedQuery<T> filtre(TypedQuery<T> requete, Optional<StatutLigneReprise> statut) {
        return requete.setParameter("tous", statut.isEmpty()).setParameter("statut", statut.map(StatutLigneReprise::name).orElse(""));
    }

    private static LotRepriseVue vue(LotRepriseJpa lot) {
        LotRepriseJpa.Etat etat = lot.etat();
        LotRepriseJpa.Suivi suivi = lot.suivi();
        return new LotRepriseVue(lot.id(), lot.demande().numero(), lot.demande().type(), lot.demande().activer(),
                Optional.ofNullable(lot.demande().dateOuverture()), etat.etat(),
                new CompteursLotVue(etat.lignes(), etat.aAppliquer(), etat.inchangees(), etat.appliquees(), etat.rejetees()),
                new LotRepriseVue.Instants(lot.depot().le(), Optional.ofNullable(suivi.application().le()), suivi.applications()),
                suivi.version());
    }
}
