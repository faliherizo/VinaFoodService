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
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.ControlePrixSql;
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
 * Factures fournisseur (Hibernate, requêtes natives ; ADR 0009) dans la portée du tenant, en ajout seul : un numéro déjà saisi chez le
 * fournisseur (contrainte {@code facture_numero_uk}) devient {@link NumeroFactureDejaSaisi}.
 */
@Repository
public class FactureRepositoryAdaptateur implements FactureRepository {

    static final UUID AUCUN = new UUID(0, 0);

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
            entites.createNativeQuery(ControlePrixSql.INSERTION_FACTURE).setParameter("locataire", facture.locataire().valeur())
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
        entites.createNativeQuery(ControlePrixSql.INSERTION_LIGNE_FACTURE).setParameter("locataire", facture.locataire().valeur())
                .setParameter("facture", facture.id().valeur()).setParameter("rang", rang).setParameter("denree", ligne.denree().valeur())
                .setParameter("designation", ligne.designation()).setParameter("quantite", ligne.quantite())
                .setParameter("prix", ligne.prix())
                .setParameter("montantTenue", Conversion.montant(ligne.montant(), facture.taux())).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FactureId> numero(LocataireId locataire, FournisseurId fournisseur, NumeroFacture numero) {
        portee.appliquer(locataire);
        return entites.createNativeQuery(ControlePrixSql.FACTURE_PAR_NUMERO).setParameter("locataire", locataire.valeur())
                .setParameter("fournisseur", fournisseur.valeur()).setParameter("numero", numero.valeur()).getResultList().stream()
                .findFirst().map(id -> new FactureId((UUID) id));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FactureFournisseur> charger(LocataireId locataire, FactureId facture) {
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(ControlePrixSql.FACTURE).setParameter("locataire", locataire.valeur())
                .setParameter("id", facture.valeur()).getResultList();
        return assembler(locataire, entetes).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FactureFournisseur> deLaSemaine(LocataireId locataire, FiltreFactures filtre) {
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(ControlePrixSql.FACTURES_SEMAINE).setParameter("locataire", locataire.valeur())
                .setParameter("du", filtre.semaine().du()).setParameter("au", filtre.semaine().au())
                .setParameter("tousFournisseurs", filtre.fournisseur().isEmpty())
                .setParameter("fournisseur", filtre.fournisseur().map(FournisseurId::valeur).orElse(AUCUN))
                .setParameter("tousSites", filtre.sites().isEmpty())
                .setParameter("sites", filtre.sites().filter(sites -> !sites.isEmpty())
                        .map(sites -> sites.stream().map(SiteId::valeur).toList()).orElse(List.of(AUCUN)))
                .setParameter("limite", filtre.limite()).getResultList();
        return assembler(locataire, entetes);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FactureFournisseur> dansLaPeriode(LocataireId locataire, FiltrePeriodeFactures filtre) {
        if (filtre.sites().isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(ControlePrixSql.FACTURES_SEMAINE).setParameter("locataire", locataire.valeur())
                .setParameter("du", filtre.du()).setParameter("au", filtre.au()).setParameter("tousFournisseurs", true)
                .setParameter("fournisseur", AUCUN).setParameter("tousSites", false)
                .setParameter("sites", filtre.sites().stream().map(SiteId::valeur).toList())
                .setParameter("limite", filtre.limite()).getResultList();
        return assembler(locataire, entetes);
    }

    private List<FactureFournisseur> assembler(LocataireId locataire, List<?> entetes) {
        if (entetes.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = entetes.stream().map(Object[].class::cast).map(colonnes -> (UUID) colonnes[0]).toList();
        List<?> brutes = entites.createNativeQuery(ControlePrixSql.LIGNES_FACTURES).setParameter("locataire", locataire.valeur())
                .setParameter("factures", ids).getResultList();
        Map<UUID, List<Object[]>> lignes = brutes.stream().map(Object[].class::cast)
                .collect(Collectors.groupingBy(ligne -> (UUID) ligne[0]));
        return entetes.stream().map(Object[].class::cast).map(colonnes -> ControlePrixPersistanceMappeur.facture(locataire, colonnes,
                lignes.getOrDefault((UUID) colonnes[0], List.of()))).toList();
    }
}
