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
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.enregistrement.DemandeEnregistrement;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixVueMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Projections du contrôle des prix (HQL paramétré, sous la RLS du tenant ; ADR 0003, 0189). */
@Component
public class ControlePrixLectureAdaptateur implements ControlePrixLecture {

    private static final String FILTRE_DEMANDES = """
             and (:tousEtats = true or d.etat = :etat) and (:tousFournisseurs = true or d.fournisseurId = :fournisseur)
            and (:tousSites = true or d.siteId in (:sites)) and (:sansBrouillons = false or d.etat <> 'BROUILLON')""";
    private static final String DEMANDES = DemandeAjustementRepositoryAdaptateur.COLONNES_DEMANDE + FILTRE_DEMANDES
            + " order by d.prepareeLe desc, d.numero";
    private static final String NOMBRE_DEMANDES = "select count(*) from DemandeAjustementJpa d where d.locataireId = :locataire"
            + FILTRE_DEMANDES;
    private static final String LIGNES_DEMANDEES = """
            select d.factureId, l.denreeId, d.id, d.numero, d.nature, d.etat from LigneAjustementJpa l
            join DemandeAjustementJpa d on d.locataireId = l.locataireId and d.id = l.demandeId
            where l.locataireId = :locataire and d.factureId in (:factures) and d.etat <> 'REFUSEE'""";
    /**
     * Dernier nom retenu de chaque fournisseur facturé : l'ancien {@code DISTINCT ON} devient un rang par groupe. Servi par l'index
     * {@code facture_fournisseur_saisie_ix} (VF-84) ; son plan est gardé par {@code FournisseursFacturesIndexPostgresTest}, qui
     * recopie cette requête : les modifier ensemble.
     */
    private static final String FOURNISSEURS = """
            select r.fournisseurId, r.fournisseurNom from (
                select f.fournisseurId as fournisseurId, f.fournisseurNom as fournisseurNom,
                       row_number() over (partition by f.fournisseurId order by f.saisieLe desc, f.id) as rang
                from FactureJpa f where f.locataireId = :locataire) r
            where r.rang = 1 order by r.fournisseurId""";
    private static final int FOURNISSEURS_MAXIMUM = 200;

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
        return entites.createQuery(LIGNES_DEMANDEES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("factures", factures.stream().map(FactureId::valeur).toList()).getResultList().stream()
                .map(colonnes -> new LigneDemandeeVue((UUID) colonnes[0], (UUID) colonnes[1], (UUID) colonnes[2], (String) colonnes[3],
                        NatureAjustement.valueOf((String) colonnes[4]), EtatAjustement.valueOf((String) colonnes[5]))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DemandeVue> demandes(LocataireId locataire, CriteresDemandes criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtrer(entites.createQuery(NOMBRE_DEMANDES, Long.class), locataire, criteres).getSingleResult();
        List<DemandeEnregistrement> lignes = filtrer(entites.createQuery(DEMANDES, DemandeEnregistrement.class), locataire, criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        List<DemandeVue> demandes = lignes.stream()
                .map(lue -> ControlePrixVueMappeur.demande(ControlePrixPersistanceMappeur.demande(locataire, lue, List.of()),
                        facture(lue), lue.montant())).toList();
        return new Page<>(demandes, pagination.page(), pagination.taille(), total);
    }

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, LocataireId locataire, CriteresDemandes criteres) {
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
        return entites.createQuery(DemandeAjustementRepositoryAdaptateur.DEMANDE, DemandeEnregistrement.class)
                .setParameter("locataire", locataire.valeur()).setParameter("id", demande.valeur()).getResultList().stream().findFirst()
                .flatMap(lue -> registres.demandes().charger(locataire, demande)
                        .map(chargee -> ControlePrixVueMappeur.detail(chargee, facture(lue))));
    }

    private static ControlePrixVueMappeur.Facture facture(DemandeEnregistrement lue) {
        return new ControlePrixVueMappeur.Facture(lue.factureNumero(), lue.fournisseurNom());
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
        return entites.createQuery(FOURNISSEURS, Object[].class).setParameter("locataire", locataire.valeur())
                .setMaxResults(FOURNISSEURS_MAXIMUM).getResultList().stream()
                .map(colonnes -> new FournisseurFactureVue((UUID) colonnes[0], (String) colonnes[1]))
                .sorted(Comparator.comparing(FournisseurFactureVue::nom).thenComparing(FournisseurFactureVue::id)).toList();
    }
}
