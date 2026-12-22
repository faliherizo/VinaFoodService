package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.NumeroFactureDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.Conversion;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltreFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltrePeriodeFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Factures fournisseur (HQL, ADR 0189) dans la portée du tenant, en ajout seul : un numéro déjà saisi chez le fournisseur (contrainte
 * {@code facture_numero_uk}) devient {@link NumeroFactureDejaSaisi}.
 */
@Repository
public class FactureRepositoryAdaptateur implements FactureRepository {

    static final UUID AUCUN = new UUID(0, 0);

    private static final String INSERTION_FACTURE = """
            insert into FactureJpa (locataireId, id, numero, dateFacture, fournisseurId, fournisseurNom, siteId, commandeId,
                                    commandeNumero, devise, saisiePar, saisieLe, deviseTenue, taux, tauxDateEffet)
            values (:locataire, :id, :numero, :date, :fournisseur, :fournisseurNom, :site, :commande, :commandeNumero, :devise, :par,
                    :le, :deviseTenue, :taux, :tauxDate)""";
    private static final String INSERTION_LIGNE = """
            insert into LigneFactureJpa (locataireId, factureId, rang, denreeId, designation, quantite, prix, montantTenue)
            values (:locataire, :facture, :rang, :denree, :designation, :quantite, :prix, :montantTenue)""";
    /** Colonnes d'une facture, dans l'ordre que lit {@link ControlePrixPersistanceMappeur#facture}. */
    private static final String COLONNES = """
            select f.id, f.numero, f.dateFacture, f.fournisseurId, f.fournisseurNom, f.siteId, f.commandeId, f.commandeNumero, f.devise,
                   f.saisiePar, f.saisieLe, f.deviseTenue, f.taux, f.tauxDateEffet
            from FactureJpa f where f.locataireId = :locataire""";
    private static final String FACTURE = COLONNES + " and f.id = :id";
    private static final String PAR_NUMERO = """
            select f.id from FactureJpa f where f.locataireId = :locataire and f.fournisseurId = :fournisseur and f.numero = :numero""";
    /** Factures d'une semaine (ou d'une période, VF-60), filtrées par fournisseur et par sites ; la borne est posée par l'appelant. */
    private static final String FACTURES_SEMAINE = COLONNES + """
             and f.dateFacture between :du and :au and (:tousFournisseurs = true or f.fournisseurId = :fournisseur)
            and (:tousSites = true or f.siteId in (:sites)) order by f.dateFacture, f.fournisseurNom, f.numero""";
    private static final String LIGNES = """
            select l.factureId, l.rang, l.denreeId, l.designation, l.quantite, l.prix from LigneFactureJpa l
            where l.locataireId = :locataire and l.factureId in (:factures) order by l.factureId, l.rang""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public FactureRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(FactureFournisseur facture) {
        portee.appliquer(facture.locataire());
        FactureFournisseur.Entete entete = facture.entete();
        try {
            entites.createQuery(INSERTION_FACTURE).setParameter("locataire", facture.locataire().valeur())
                    .setParameter("id", facture.id().valeur()).setParameter("numero", entete.emission().numero().valeur())
                    .setParameter("date", entete.emission().date()).setParameter("fournisseur", entete.fournisseur().valeur())
                    .setParameter("fournisseurNom", entete.fournisseurNom()).setParameter("site", entete.site().valeur())
                    .setParameter("commande", entete.commande().id()).setParameter("commandeNumero", entete.commande().numero())
                    .setParameter("devise", entete.devise().code()).setParameter("par", facture.saisie().par().sujet())
                    .setParameter("le", facture.saisie().le()).setParameter("deviseTenue", facture.taux().cible().code())
                    .setParameter("taux", facture.taux().taux()).setParameter("tauxDate", facture.taux().dateEffet()).executeUpdate();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NumeroFactureDejaSaisi::new);
        }
        IntStream.range(0, facture.lignes().size()).forEach(rang -> inserer(facture, rang + 1, facture.lignes().get(rang)));
    }

    private void inserer(FactureFournisseur facture, int rang, LigneFacture ligne) {
        entites.createQuery(INSERTION_LIGNE).setParameter("locataire", facture.locataire().valeur())
                .setParameter("facture", facture.id().valeur()).setParameter("rang", rang).setParameter("denree", ligne.denree().valeur())
                .setParameter("designation", ligne.designation()).setParameter("quantite", ligne.quantite())
                .setParameter("prix", ligne.prix())
                .setParameter("montantTenue", Conversion.montant(ligne.montant(), facture.taux())).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FactureId> numero(LocataireId locataire, FournisseurId fournisseur, NumeroFacture numero) {
        portee.appliquer(locataire);
        return entites.createQuery(PAR_NUMERO, UUID.class).setParameter("locataire", locataire.valeur())
                .setParameter("fournisseur", fournisseur.valeur()).setParameter("numero", numero.valeur()).getResultList().stream()
                .findFirst().map(FactureId::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FactureFournisseur> charger(LocataireId locataire, FactureId facture) {
        portee.appliquer(locataire);
        List<Object[]> entetes = entites.createQuery(FACTURE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("id", facture.valeur()).getResultList();
        return assembler(locataire, entetes).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FactureFournisseur> deLaSemaine(LocataireId locataire, FiltreFactures filtre) {
        portee.appliquer(locataire);
        List<Object[]> entetes = entites.createQuery(FACTURES_SEMAINE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("du", filtre.semaine().du()).setParameter("au", filtre.semaine().au())
                .setParameter("tousFournisseurs", filtre.fournisseur().isEmpty())
                .setParameter("fournisseur", filtre.fournisseur().map(FournisseurId::valeur).orElse(AUCUN))
                .setParameter("tousSites", filtre.sites().isEmpty())
                .setParameter("sites", filtre.sites().filter(sites -> !sites.isEmpty())
                        .map(sites -> sites.stream().map(SiteId::valeur).toList()).orElse(List.of(AUCUN)))
                .setMaxResults(filtre.limite()).getResultList();
        return assembler(locataire, entetes);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FactureFournisseur> dansLaPeriode(LocataireId locataire, FiltrePeriodeFactures filtre) {
        if (filtre.sites().isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        List<Object[]> entetes = entites.createQuery(FACTURES_SEMAINE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("du", filtre.du()).setParameter("au", filtre.au()).setParameter("tousFournisseurs", true)
                .setParameter("fournisseur", AUCUN).setParameter("tousSites", false)
                .setParameter("sites", filtre.sites().stream().map(SiteId::valeur).toList())
                .setMaxResults(filtre.limite()).getResultList();
        return assembler(locataire, entetes);
    }

    private List<FactureFournisseur> assembler(LocataireId locataire, List<Object[]> entetes) {
        if (entetes.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = entetes.stream().map(colonnes -> (UUID) colonnes[0]).toList();
        Map<UUID, List<Object[]>> lignes = entites.createQuery(LIGNES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("factures", ids).getResultList().stream().collect(Collectors.groupingBy(ligne -> (UUID) ligne[0]));
        return entetes.stream().map(colonnes -> ControlePrixPersistanceMappeur.facture(locataire, colonnes,
                lignes.getOrDefault((UUID) colonnes[0], List.of()))).toList();
    }
}
