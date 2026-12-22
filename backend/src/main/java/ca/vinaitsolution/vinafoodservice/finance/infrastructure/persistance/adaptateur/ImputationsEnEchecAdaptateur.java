package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ReservationFile;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationsEnEchecLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ImputationEnEchecVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ImputationEnEchecJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ImputationsPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * File de reprise des imputations en échec (HQL, ADR 0169, 0189) dans la portée du tenant : un fait n'y figure qu'une fois (unicité de
 * la source et de l'identifiant du fait) ; consigné de nouveau, il n'est remis en attente que s'il était clos ; ses lignes en ajout
 * seul. Les essais dus sont réservés en {@code PESSIMISTIC_WRITE} en sautant les lignes qu'une autre instance tient
 * ({@link ReservationFile}), puis repoussés de la durée du bail.
 */
@Repository
public class ImputationsEnEchecAdaptateur implements ImputationsEnEchecRepository, ImputationsEnEchecLecture {

    /** Colonnes d'une imputation, dans l'ordre que lit {@link ImputationsPersistanceMappeur}. */
    private static final String COLONNES = """
            select i.id, i.genre, i.source, i.faitId, i.commandeId, i.reference, i.dateEffet, i.devise, i.etat, i.essais,
                   i.prochainEssai, i.dernierCode, i.consigneeLe, i.repriseLe
            from ImputationEnEchecJpa i where i.locataireId = :locataire""";
    /** Premier échec d'un fait ; sans effet si le fait est déjà consigné. */
    private static final String CONSIGNATION = """
            insert into ImputationEnEchecJpa (locataireId, id, genre, source, faitId, commandeId, reference, dateEffet, devise, etat,
                                              essais, prochainEssai, dernierCode, consigneeLe)
            values (:locataire, :id, :genre, :source, :fait, :commande, :reference, :dateEffet, :devise, :etat, :essais, :prochainEssai,
                    :code, :le)
            on conflict (locataireId, source, faitId) do nothing""";
    /** Fait déjà consigné et clos (repris ou abandonné) : remis en attente ; un fait encore en attente ne change pas. */
    private static final String REMISE_EN_ATTENTE = """
            update ImputationEnEchecJpa i set i.etat = :etat, i.essais = :essais, i.prochainEssai = :prochainEssai, i.dernierCode = :code,
                   i.repriseLe = null
            where i.locataireId = :locataire and i.source = :source and i.faitId = :fait and i.etat <> 'EN_ATTENTE'""";
    private static final String IDENTIFIANT = """
            select i.id from ImputationEnEchecJpa i where i.locataireId = :locataire and i.source = :source and i.faitId = :fait""";
    private static final String INSERTION_LIGNE = """
            insert into LigneImputationEnEchecJpa (locataireId, imputationId, rang, siteId, nature, montant)
            values (:locataire, :imputation, :rang, :site, :nature, :montant)
            on conflict do nothing""";
    private static final String PAR_IDENTIFIANT = COLONNES + " and i.id = :id";
    private static final String LIGNES = """
            select l.imputationId, l.siteId, l.nature, l.montant from LigneImputationEnEchecJpa l
            where l.locataireId = :locataire and l.imputationId in (:imputations) order by l.imputationId, l.rang""";
    /** Une seule racine verrouillée ; les lignes qu'une autre instance tient sont sautées ({@link ReservationFile}). */
    private static final String DUES = """
            select i from ImputationEnEchecJpa i where i.locataireId = :locataire and i.etat = 'EN_ATTENTE'
            and i.prochainEssai <= :maintenant order by i.prochainEssai, i.id""";
    private static final String REPOUSSER = """
            update ImputationEnEchecJpa i set i.prochainEssai = :bail where i.locataireId = :locataire and i.id in (:ids)""";
    private static final String MISE_A_JOUR = """
            update ImputationEnEchecJpa i set i.etat = :etat, i.essais = :essais, i.prochainEssai = :prochainEssai, i.dernierCode = :code,
                   i.repriseLe = :repriseLe
            where i.locataireId = :locataire and i.id = :id""";
    private static final String FILTRE = " and (:tousEtats = true or i.etat = :etat)";
    private static final String NOMBRE = "select count(*) from ImputationEnEchecJpa i where i.locataireId = :locataire" + FILTRE;
    private static final String LISTE = COLONNES + FILTRE + " order by i.consigneeLe desc, i.id";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ImputationsEnEchecAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void consigner(ImputationEnEchec imputation) {
        portee.appliquer(imputation.locataire());
        ImputationsPersistanceMappeur.Colonnes colonnes = ImputationsPersistanceMappeur.colonnes(imputation.fait());
        int inserees = suivre(entites.createQuery(CONSIGNATION), imputation).setParameter("id", imputation.id().valeur())
                .setParameter("genre", colonnes.genre()).setParameter("commande", colonnes.commande().orElse(null))
                .setParameter("reference", colonnes.reference().orElse(null)).setParameter("dateEffet", colonnes.date().orElse(null))
                .setParameter("devise", colonnes.devise().orElse(null)).setParameter("le", imputation.consigneeLe()).executeUpdate();
        if (inserees == 1) {
            insererLignes(imputation, imputation.id().valeur());
        } else if (suivre(entites.createQuery(REMISE_EN_ATTENTE), imputation).executeUpdate() == 1) {
            insererLignes(imputation, entites.createQuery(IDENTIFIANT, UUID.class).setParameter("locataire", imputation.locataire().valeur())
                    .setParameter("source", imputation.fait().source().name()).setParameter("fait", imputation.fait().fait())
                    .getSingleResult());
        }
    }

    /** Tenant, fait et suivi d'une consignation, communs à l'insertion et à la remise en attente. */
    private static Query suivre(Query requete, ImputationEnEchec imputation) {
        ImputationEnEchec.Suivi suivi = imputation.suivi();
        return requete.setParameter("locataire", imputation.locataire().valeur()).setParameter("source", imputation.fait().source().name())
                .setParameter("fait", imputation.fait().fait()).setParameter("etat", suivi.etat().name())
                .setParameter("essais", suivi.essais()).setParameter("prochainEssai", suivi.prochainEssai().orElse(null))
                .setParameter("code", suivi.dernierCode());
    }

    private void insererLignes(ImputationEnEchec imputation, UUID id) {
        if (!(imputation.fait() instanceof FaitBudgetaire.Ecritures ecritures)) {
            return;
        }
        for (int rang = 1; rang <= ecritures.lignes().size(); rang++) {
            FaitBudgetaire.Ligne ligne = ecritures.lignes().get(rang - 1);
            entites.createQuery(INSERTION_LIGNE).setParameter("locataire", imputation.locataire().valeur())
                    .setParameter("imputation", id).setParameter("rang", rang).setParameter("site", ligne.site())
                    .setParameter("nature", ligne.nature().name()).setParameter("montant", ligne.montant()).executeUpdate();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ImputationEnEchec> charger(LocataireId locataire, ImputationEnEchecId id) {
        portee.appliquer(locataire);
        List<Object[]> lignes = entites.createQuery(PAR_IDENTIFIANT, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("id", id.valeur()).getResultList();
        return reconstituer(locataire, lignes).stream().findFirst();
    }

    @Override
    @Transactional
    public void enregistrer(ImputationEnEchec imputation) {
        portee.appliquer(imputation.locataire());
        ImputationEnEchec.Suivi suivi = imputation.suivi();
        entites.createQuery(MISE_A_JOUR).setParameter("locataire", imputation.locataire().valeur())
                .setParameter("id", imputation.id().valeur()).setParameter("etat", suivi.etat().name())
                .setParameter("essais", suivi.essais()).setParameter("prochainEssai", suivi.prochainEssai().orElse(null))
                .setParameter("code", suivi.dernierCode()).setParameter("repriseLe", suivi.repriseLe().orElse(null)).executeUpdate();
    }

    @Override
    @Transactional
    @LectureComposeeBornee(borne = "≤ 50 imputations réservées ; leurs lignes (≤ 20 chacune) en une lecture")
    public List<ImputationEnEchec> reserverDues(LocataireId locataire, Instant maintenant, Duration bail, int limite) {
        portee.appliquer(locataire);
        List<ImputationEnEchecJpa> dues = entites.createQuery(DUES, ImputationEnEchecJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("maintenant", maintenant).setMaxResults(limite).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint(ReservationFile.DELAI_VERROU, ReservationFile.SAUTER_TENUES).getResultList();
        if (dues.isEmpty()) {
            return List.of();
        }
        Instant repousse = maintenant.plus(bail);
        List<UUID> ids = dues.stream().map(ImputationEnEchecJpa::id).toList();
        entites.createQuery(REPOUSSER).setParameter("bail", repousse).setParameter("locataire", locataire.valeur())
                .setParameter("ids", ids).executeUpdate();
        dues.forEach(entites::detach);
        Map<UUID, List<FaitBudgetaire.Ligne>> ecritures = lignes(locataire, ids);
        return dues.stream().map(due -> ImputationsPersistanceMappeur.imputation(locataire, due, repousse,
                ecritures.getOrDefault(due.id(), List.of()))).sorted(Comparator.comparing(ImputationEnEchec::consigneeLe)).toList();
    }

    private List<ImputationEnEchec> reconstituer(LocataireId locataire, List<Object[]> entetes) {
        if (entetes.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<FaitBudgetaire.Ligne>> ecritures = lignes(locataire, entetes.stream().map(colonnes -> (UUID) colonnes[0]).toList());
        return entetes.stream().map(colonnes -> ImputationsPersistanceMappeur.imputation(locataire, colonnes,
                ecritures.getOrDefault((UUID) colonnes[0], List.of()))).toList();
    }

    /** Lignes des imputations désignées, en une lecture, groupées par imputation et dans l'ordre de leur rang. */
    private Map<UUID, List<FaitBudgetaire.Ligne>> lignes(LocataireId locataire, List<UUID> imputations) {
        return entites.createQuery(LIGNES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("imputations", imputations).getResultList().stream()
                .collect(Collectors.groupingBy(colonnes -> (UUID) colonnes[0],
                        Collectors.mapping(ImputationsPersistanceMappeur::ligne, Collectors.toList())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ImputationEnEchecVue> imputations(LocataireId locataire, Optional<EtatReprise> etat, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtrer(entites.createQuery(NOMBRE, Long.class), locataire, etat).getSingleResult();
        List<Object[]> lignes = filtrer(entites.createQuery(LISTE, Object[].class), locataire, etat)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        return new Page<>(lignes.stream().map(ImputationsPersistanceMappeur::vue).toList(), pagination.page(), pagination.taille(), total);
    }

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, LocataireId locataire, Optional<EtatReprise> etat) {
        return requete.setParameter("locataire", locataire.valeur()).setParameter("tousEtats", etat.isEmpty())
                .setParameter("etat", etat.map(EtatReprise::name).orElse(""));
    }
}
