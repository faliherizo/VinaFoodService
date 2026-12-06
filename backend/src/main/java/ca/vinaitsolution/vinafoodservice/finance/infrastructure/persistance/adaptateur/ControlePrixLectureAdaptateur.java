package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FournisseurFactureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneDemandeeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixVueMappeur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.ControlePrixSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Projections du contrôle des prix (requêtes natives paramétrées, sous la RLS du tenant ; ADR 0003, 0009). */
@Component
public class ControlePrixLectureAdaptateur implements ControlePrixLecture {

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final Registres registres;

    /** Demandes et paramètres, relus en agrégats pour le détail. */
    public record Registres(DemandeAjustementRepository demandes, ParametresControleRepository parametres) {
    }

    public ControlePrixLectureAdaptateur(EntityManager entites, PorteeLocataire portee, Registres registres) {
        this.entites = entites;
        this.portee = portee;
        this.registres = registres;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "les factures d'une semaine contrôlée (≤ 300) ; une requête")
    public List<LigneDemandeeVue> lignesDemandees(LocataireId locataire, Set<FactureId> factures) {
        if (factures.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(ControlePrixSql.LIGNES_DEMANDEES).setParameter("locataire", locataire.valeur())
                .setParameter("factures", factures.stream().map(FactureId::valeur).toList()).getResultList();
        return lignes.stream().map(Object[].class::cast).map(colonnes -> new LigneDemandeeVue((UUID) colonnes[0], (UUID) colonnes[1],
                (UUID) colonnes[2], (String) colonnes[3], NatureAjustement.valueOf((String) colonnes[4]),
                EtatAjustement.valueOf((String) colonnes[5]))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DemandeVue> demandes(LocataireId locataire, CriteresDemandes criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = ((Number) filtrer(entites.createNativeQuery(ControlePrixSql.NOMBRE_DEMANDES), locataire, criteres).getSingleResult())
                .longValue();
        List<?> lignes = filtrer(entites.createNativeQuery(ControlePrixSql.DEMANDES), locataire, criteres)
                .setParameter("taille", pagination.taille()).setParameter("decalage", pagination.decalage()).getResultList();
        List<DemandeVue> demandes = lignes.stream().map(Object[].class::cast)
                .map(colonnes -> ControlePrixVueMappeur.demande(ControlePrixPersistanceMappeur.demande(locataire, colonnes, List.of()),
                        facture(colonnes), (BigDecimal) colonnes[23])).toList();
        return new Page<>(demandes, pagination.page(), pagination.taille(), total);
    }

    private static Query filtrer(Query requete, LocataireId locataire, CriteresDemandes criteres) {
        return requete.setParameter("locataire", locataire.valeur())
                .setParameter("tousEtats", criteres.etat().isEmpty())
                .setParameter("etat", criteres.etat().map(EtatAjustement::name).orElse(""))
                .setParameter("tousFournisseurs", criteres.fournisseur().isEmpty())
                .setParameter("fournisseur", criteres.fournisseur().map(FournisseurId::valeur).orElse(FactureRepositoryAdaptateur.AUCUN))
                .setParameter("tousSites", criteres.sites().isEmpty())
                .setParameter("sites", criteres.sites().filter(sites -> !sites.isEmpty()).map(sites -> sites.stream().map(SiteId::valeur)
                        .toList()).orElse(List.of(FactureRepositoryAdaptateur.AUCUN)))
                .setParameter("sansBrouillons", criteres.sansBrouillons());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DemandeDetailVue> demande(LocataireId locataire, DemandeId demande) {
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(ControlePrixSql.DEMANDE).setParameter("locataire", locataire.valeur())
                .setParameter("id", demande.valeur()).getResultList();
        return entetes.stream().map(Object[].class::cast).findFirst().flatMap(colonnes -> registres.demandes().charger(locataire, demande)
                .map(chargee -> ControlePrixVueMappeur.detail(chargee, facture(colonnes))));
    }

    private static ControlePrixVueMappeur.Facture facture(Object[] colonnes) {
        return new ControlePrixVueMappeur.Facture((String) colonnes[21], (String) colonnes[22]);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresControleVue> parametres(LocataireId locataire) {
        return registres.parametres().charger(locataire).map(ControlePrixVueMappeur::parametres);
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<FournisseurFactureVue> fournisseurs(LocataireId locataire) {
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(ControlePrixSql.FOURNISSEURS_FACTURES).setParameter("locataire", locataire.valeur())
                .getResultList();
        return lignes.stream().map(Object[].class::cast).map(colonnes -> new FournisseurFactureVue((UUID) colonnes[0], (String) colonnes[1]))
                .sorted(Comparator.comparing(FournisseurFactureVue::nom).thenComparing(FournisseurFactureVue::id)).toList();
    }
}
