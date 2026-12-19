package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationsEnEchecLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ImputationEnEchecVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ImputationsPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.ImputationsSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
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
 * File de reprise des imputations en échec (Hibernate, requêtes natives ; ADR 0009, 0169) dans la portée du tenant : un fait n'y
 * figure qu'une fois (contrainte d'unicité sur la source et l'identifiant du fait), ses lignes en ajout seul ; les essais dus sont
 * réservés sous {@code FOR UPDATE SKIP LOCKED}.
 */
@Repository
public class ImputationsEnEchecAdaptateur implements ImputationsEnEchecRepository, ImputationsEnEchecLecture {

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
        ImputationEnEchec.Suivi suivi = imputation.suivi();
        List<?> retenues = entites.createNativeQuery(ImputationsSql.CONSIGNATION)
                .setParameter("locataire", imputation.locataire().valeur()).setParameter("id", imputation.id().valeur())
                .setParameter("genre", colonnes.genre()).setParameter("source", imputation.fait().source().name())
                .setParameter("fait", imputation.fait().fait()).setParameter("commande", colonnes.commande().orElse(null))
                .setParameter("reference", colonnes.reference().orElse(null)).setParameter("dateEffet", colonnes.date().orElse(null))
                .setParameter("devise", colonnes.devise().orElse(null)).setParameter("etat", suivi.etat().name())
                .setParameter("essais", suivi.essais()).setParameter("prochainEssai", suivi.prochainEssai().orElse(null))
                .setParameter("code", suivi.dernierCode()).setParameter("le", imputation.consigneeLe()).getResultList();
        retenues.stream().map(UUID.class::cast).forEach(id -> insererLignes(imputation, id));
    }

    private void insererLignes(ImputationEnEchec imputation, UUID id) {
        if (!(imputation.fait() instanceof FaitBudgetaire.Ecritures ecritures)) {
            return;
        }
        for (int rang = 1; rang <= ecritures.lignes().size(); rang++) {
            FaitBudgetaire.Ligne ligne = ecritures.lignes().get(rang - 1);
            entites.createNativeQuery(ImputationsSql.INSERTION_LIGNE).setParameter("locataire", imputation.locataire().valeur())
                    .setParameter("imputation", id).setParameter("rang", rang).setParameter("site", ligne.site())
                    .setParameter("nature", ligne.nature().name()).setParameter("montant", ligne.montant()).executeUpdate();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ImputationEnEchec> charger(LocataireId locataire, ImputationEnEchecId id) {
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(ImputationsSql.PAR_IDENTIFIANT).setParameter("locataire", locataire.valeur())
                .setParameter("id", id.valeur()).getResultList();
        return reconstituer(locataire, lignes).stream().findFirst();
    }

    @Override
    @Transactional
    public void enregistrer(ImputationEnEchec imputation) {
        portee.appliquer(imputation.locataire());
        ImputationEnEchec.Suivi suivi = imputation.suivi();
        entites.createNativeQuery(ImputationsSql.MISE_A_JOUR).setParameter("locataire", imputation.locataire().valeur())
                .setParameter("id", imputation.id().valeur()).setParameter("etat", suivi.etat().name())
                .setParameter("essais", suivi.essais()).setParameter("prochainEssai", suivi.prochainEssai().orElse(null))
                .setParameter("code", suivi.dernierCode()).setParameter("repriseLe", suivi.repriseLe().orElse(null)).executeUpdate();
    }

    @Override
    @Transactional
    @LectureComposeeBornee(borne = "≤ 50 imputations réservées ; leurs lignes (≤ 20 chacune) en une lecture")
    public List<ImputationEnEchec> reserverDues(LocataireId locataire, Instant maintenant, Duration bail, int limite) {
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(ImputationsSql.RESERVATION).setParameter("locataire", locataire.valeur())
                .setParameter("bail", maintenant.plus(bail)).setParameter("maintenant", maintenant).setParameter("limite", limite)
                .getResultList();
        return reconstituer(locataire, lignes).stream().sorted(Comparator.comparing(ImputationEnEchec::consigneeLe)).toList();
    }

    private List<ImputationEnEchec> reconstituer(LocataireId locataire, List<?> lignes) {
        List<Object[]> entetes = lignes.stream().map(Object[].class::cast).toList();
        if (entetes.isEmpty()) {
            return List.of();
        }
        List<?> details = entites.createNativeQuery(ImputationsSql.LIGNES).setParameter("locataire", locataire.valeur())
                .setParameter("imputations", entetes.stream().map(colonnes -> (UUID) colonnes[0]).toList()).getResultList();
        Map<UUID, List<FaitBudgetaire.Ligne>> ecritures = details.stream().map(Object[].class::cast).collect(Collectors.groupingBy(
                colonnes -> (UUID) colonnes[0], Collectors.mapping(ImputationsPersistanceMappeur::ligne, Collectors.toList())));
        return entetes.stream().map(colonnes -> ImputationsPersistanceMappeur.imputation(locataire, colonnes,
                ecritures.getOrDefault((UUID) colonnes[0], List.of()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ImputationEnEchecVue> imputations(LocataireId locataire, Optional<EtatReprise> etat, Pagination pagination) {
        portee.appliquer(locataire);
        long total = ((Number) filtrer(entites.createNativeQuery(ImputationsSql.NOMBRE), locataire, etat).getSingleResult()).longValue();
        List<?> lignes = filtrer(entites.createNativeQuery(ImputationsSql.LISTE), locataire, etat)
                .setParameter("taille", pagination.taille()).setParameter("decalage", pagination.decalage()).getResultList();
        return new Page<>(lignes.stream().map(Object[].class::cast).map(ImputationsPersistanceMappeur::vue).toList(), pagination.page(),
                pagination.taille(), total);
    }

    private static Query filtrer(Query requete, LocataireId locataire, Optional<EtatReprise> etat) {
        return requete.setParameter("locataire", locataire.valeur()).setParameter("tousEtats", etat.isEmpty())
                .setParameter("etat", etat.map(EtatReprise::name).orElse(""));
    }
}
