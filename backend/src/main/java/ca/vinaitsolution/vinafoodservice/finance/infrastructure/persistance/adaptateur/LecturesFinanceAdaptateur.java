package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TransfertLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.ChargeInterneDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.LigneTransfertDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.LotTransfertDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.ParametresFinanceDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.TransfertDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ChargeInterneJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.LigneTransfertJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.TransfertJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.FinancePersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Projections des transferts et des paramètres (ADR 0003) : page d'un site selon le sens (clause fixe choisie, paramètres liés), puis
 * les lignes et les charges de la page en deux requêtes ; détail lu sans l'agrégat.
 */
public class LecturesFinanceAdaptateur implements TransfertLecture, ParametresFinanceLecture {

    /** Liste des transferts d'un site : clause du sens choisie parmi les constantes, paramètres liés. */
    private static final String TRANSFERTS = "from TransfertJpa t where t.locataireId = :locataire";
    private static final String SENS_ENVOYES = " and t.siteEmetteurId = :site";
    private static final String SENS_RECUS = " and t.siteBeneficiaireId = :site";
    private static final String SENS_A_APPROUVER = " and t.siteEmetteurId = :site and t.etat = 'A_APPROUVER'";
    private static final String ORDRE = " order by t.envoyeLe desc, t.id asc";

    private final Depots depots;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Dépôts lus. */
    public record Depots(TransfertDepot transferts, LigneTransfertDepot lignes, LotTransfertDepot lots, ChargeInterneDepot charges,
                         ParametresFinanceDepot parametres) {
    }

    public LecturesFinanceAdaptateur(Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.depots = depots;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransfertVue> transferts(LocataireId locataire, CriteresTransferts criteres, Pagination pagination) {
        portee.appliquer(locataire);
        String jpql = TRANSFERTS + switch (criteres.sens()) {
            case ENVOYES -> SENS_ENVOYES;
            case RECUS -> SENS_RECUS;
            case A_APPROUVER -> SENS_A_APPROUVER;
        };
        long total = lier(entites.createQuery("select count(*) " + jpql, Long.class), locataire, criteres).getSingleResult();
        List<TransfertJpa> page = lier(entites.createQuery("select t " + jpql + ORDRE, TransfertJpa.class), locataire, criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        List<UUID> identifiants = page.stream().map(TransfertJpa::id).toList();
        Map<UUID, List<LigneTransfertJpa>> lignes = identifiants.isEmpty() ? Map.of() : depots.lignes()
                .findByLocataireIdAndTransfertIdInOrderByTransfertIdAscRangAsc(locataire.valeur(), identifiants).stream()
                .collect(Collectors.groupingBy(LigneTransfertJpa::transfertId));
        Map<UUID, ChargeInterneJpa> charges = identifiants.isEmpty() ? Map.of() : depots.charges()
                .findByLocataireIdAndTransfertIdIn(locataire.valeur(), identifiants).stream()
                .collect(Collectors.toMap(ChargeInterneJpa::transfertId, Function.identity()));
        return new Page<>(page.stream().map(ligne -> FinancePersistanceMappeur.vue(ligne, lignes.getOrDefault(ligne.id(), List.of()),
                Optional.ofNullable(charges.get(ligne.id())))).toList(), pagination.page(), pagination.taille(), total);
    }

    private static <T> TypedQuery<T> lier(TypedQuery<T> requete, LocataireId locataire, CriteresTransferts criteres) {
        return requete.setParameter("locataire", locataire.valeur()).setParameter("site", criteres.site().valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TransfertDetailVue> transfert(LocataireId locataire, TransfertId transfert) {
        portee.appliquer(locataire);
        return depots.transferts().findByLocataireIdAndId(locataire.valeur(), transfert.valeur()).map(ligne -> FinancePersistanceMappeur
                .detail(ligne, new FinancePersistanceMappeur.LignesLues(depots.lignes().findByLocataireIdAndTransfertIdOrderByRang(
                        locataire.valeur(), transfert.valeur()), depots.lots().findByLocataireIdAndTransfertIdOrderByRangAscOrdreAsc(
                        locataire.valeur(), transfert.valeur())), depots.charges().findByLocataireIdAndTransfertId(locataire.valeur(),
                        transfert.valeur())));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresFinanceVue> parametres(LocataireId locataire) {
        portee.appliquer(locataire);
        return depots.parametres().findByLocataireId(locataire.valeur()).map(FinancePersistanceMappeur::parametresVue);
    }
}
