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
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Journal financier (HQL, ADR 0160, 0189) dans la portée du tenant : écritures en ajout seul, uniques par fait, nature et site (une
 * écriture rejouée est ignorée par {@code on conflict do nothing}, sans interrompre la transaction) ; verrous de transaction par
 * commande et par facture ({@link VerrouTransactionnel}).
 */
@Repository
public class JournalRepositoryAdaptateur implements JournalRepository {

    private static final String INSERTION = """
            insert into EcritureJpa (locataireId, id, siteId, dateEffet, nature, montant, devise, source, faitId, reference, commandeId,
                                     factureId, inscritePar, inscriteLe)
            values (:locataire, :id, :site, :date, :nature, :montant, :devise, :source, :fait, :reference, :commande, :facture, :par, :le)
            on conflict (locataireId, source, faitId, nature, siteId) do nothing""";
    private static final String INSCRITE = """
            select count(*) from EcritureJpa e where e.locataireId = :locataire and e.source = :source and e.faitId = :fait
            and e.nature = :nature and e.siteId = :site""";
    /** Ancien {@code SUM(…) FILTER (WHERE …)} : une somme conditionnelle par nature ; nulle sans écriture de la nature. */
    private static final String INSCRIT_ACHAT = """
            select sum(case when e.nature = 'ENGAGEMENT' then e.montant end), sum(case when e.nature = 'COMPTE_A_PAYER' then e.montant end)
            from EcritureJpa e where e.locataireId = :locataire and e.commandeId = :commande""";
    /** Montant des factures d'une commande dans la devise de tenue : lignes converties une à une à la saisie (ADR 0172). */
    private static final String FACTURE_ACHAT = """
            select sum(l.montantTenue) from FactureJpa f
            join LigneFactureJpa l on l.locataireId = f.locataireId and l.factureId = f.id
            where f.locataireId = :locataire and f.commandeId = :commande""";
    private static final String SOLDE = """
            select f.numero, f.siteId, f.deviseTenue,
                   (select sum(l.montantTenue) from LigneFactureJpa l where l.locataireId = f.locataireId and l.factureId = f.id),
                   (select sum(e.montant) from EcritureJpa e where e.locataireId = f.locataireId and e.factureId = f.id
                    and e.nature = 'DEBOURS')
            from FactureJpa f where f.locataireId = :locataire and f.id = :facture""";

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
        ecritures.forEach(ecriture -> entites.createQuery(INSERTION).setParameter("locataire", locataire.valeur())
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
        Object[] sommes = entites.createQuery(INSCRIT_ACHAT, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("commande", commande.valeur()).getSingleResult();
        return new RegularisationAchat.Inscrit(ouZero(sommes[0]), ouZero(sommes[1]));
    }

    private static BigDecimal ouZero(Object somme) {
        return somme == null ? BigDecimal.ZERO : (BigDecimal) somme;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BigDecimal> factureAchat(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.createQuery(FACTURE_ACHAT, BigDecimal.class).setParameter("locataire", locataire.valeur())
                .setParameter("commande", commande.valeur()).getSingleResult());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean contient(LocataireId locataire, Ecriture ecriture) {
        portee.appliquer(locataire);
        return entites.createQuery(INSCRITE, Long.class).setParameter("locataire", locataire.valeur())
                .setParameter("source", ecriture.origine().source().name()).setParameter("fait", ecriture.origine().fait())
                .setParameter("nature", ecriture.mouvement().nature().name()).setParameter("site", ecriture.imputation().site().valeur())
                .getSingleResult() > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SoldeFacture> solde(LocataireId locataire, FactureId facture) {
        portee.appliquer(locataire);
        return entites.createQuery(SOLDE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("facture", facture.valeur()).getResultList().stream().findFirst()
                .map(colonnes -> new SoldeFacture((String) colonnes[0], new SiteId((UUID) colonnes[1]),
                        new Devise(((String) colonnes[2]).strip()), (BigDecimal) colonnes[3], ouZero(colonnes[4])));
    }
}
