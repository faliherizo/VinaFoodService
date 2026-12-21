package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.CleVerrou;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.RegularisationAchat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SoldeFacture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.BudgetsSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Journal financier (Hibernate, requêtes natives ; ADR 0009, 0160) dans la portée du tenant : écritures en ajout seul, uniques par
 * fait, nature et site (une écriture rejouée est ignorée) ; verrous applicatifs de transaction par commande et par facture.
 */
@Repository
public class JournalRepositoryAdaptateur implements JournalRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final VerrouTransactionnel verrou;

    public JournalRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee, VerrouTransactionnel verrou) {
        this.entites = entites;
        this.portee = portee;
        this.verrou = verrou;
    }

    @Override
    @Transactional
    public void inscrire(LocataireId locataire, List<Ecriture> ecritures) {
        portee.appliquer(locataire);
        ecritures.forEach(ecriture -> entites.createNativeQuery(BudgetsSql.INSERTION_ECRITURE).setParameter("locataire", locataire.valeur())
                .setParameter("id", ecriture.id().valeur()).setParameter("site", ecriture.imputation().site().valeur())
                .setParameter("date", ecriture.imputation().date()).setParameter("nature", ecriture.mouvement().nature().name())
                .setParameter("montant", ecriture.mouvement().montant()).setParameter("devise", ecriture.mouvement().devise().code())
                .setParameter("source", ecriture.origine().source().name()).setParameter("fait", ecriture.origine().fait())
                .setParameter("reference", ecriture.origine().reference())
                .setParameter("commande", ecriture.origine().rattachement().commande().orElse(null))
                .setParameter("facture", ecriture.origine().rattachement().facture().map(FactureId::valeur).orElse(null))
                .setParameter("par", ecriture.inscrite().par().sujet()).setParameter("le", ecriture.inscrite().le()).executeUpdate());
    }

    @Override
    @Transactional
    public void verrouillerAchat(LocataireId locataire, CommandeId commande) {
        verrouiller(locataire, CleVerrou.deLObjet("finance.achat", locataire, commande.valeur()));
    }

    @Override
    @Transactional
    public void verrouillerFacture(LocataireId locataire, FactureId facture) {
        verrouiller(locataire, CleVerrou.deLObjet("finance.facture", locataire, facture.valeur()));
    }

    private void verrouiller(LocataireId locataire, CleVerrou cle) {
        portee.appliquer(locataire);
        verrou.prendre(cle);
    }

    @Override
    @Transactional(readOnly = true)
    public RegularisationAchat.Inscrit inscritAchat(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        Object[] sommes = (Object[]) entites.createNativeQuery(BudgetsSql.INSCRIT_ACHAT).setParameter("locataire", locataire.valeur())
                .setParameter("commande", commande.valeur()).getSingleResult();
        return new RegularisationAchat.Inscrit((BigDecimal) sommes[0], (BigDecimal) sommes[1]);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BigDecimal> factureAchat(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        return Optional.ofNullable((BigDecimal) entites.createNativeQuery(BudgetsSql.FACTURE_ACHAT)
                .setParameter("locataire", locataire.valeur()).setParameter("commande", commande.valeur()).getSingleResult());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean contient(LocataireId locataire, Ecriture ecriture) {
        portee.appliquer(locataire);
        return (Boolean) entites.createNativeQuery(BudgetsSql.ECRITURE_INSCRITE).setParameter("locataire", locataire.valeur())
                .setParameter("source", ecriture.origine().source().name()).setParameter("fait", ecriture.origine().fait())
                .setParameter("nature", ecriture.mouvement().nature().name()).setParameter("site", ecriture.imputation().site().valeur())
                .getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SoldeFacture> solde(LocataireId locataire, FactureId facture) {
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(BudgetsSql.SOLDE).setParameter("locataire", locataire.valeur())
                .setParameter("facture", facture.valeur()).getResultList();
        return lignes.stream().map(Object[].class::cast).findFirst().map(colonnes -> new SoldeFacture((String) colonnes[0],
                new SiteId((UUID) colonnes[1]), new Devise(((String) colonnes[2]).strip()), (BigDecimal) colonnes[3],
                (BigDecimal) colonnes[4]));
    }
}
