package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.BudgetsSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Prévisionnels hebdomadaires saisis (Hibernate, requête native ; ADR 0009) : journal en ajout seul, la saisie la plus récente fait foi. */
@Repository
public class PrevisionnelRepositoryAdaptateur implements PrevisionnelRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PrevisionnelRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void inscrire(LocataireId locataire, PrevisionnelSaisi saisi) {
        portee.appliquer(locataire);
        entites.createNativeQuery(BudgetsSql.INSERTION_PREVISIONNEL).setParameter("locataire", locataire.valeur())
                .setParameter("site", saisi.site().valeur()).setParameter("lundi", saisi.semaine().du())
                .setParameter("semaine", saisi.semaine().toString()).setParameter("montant", saisi.montant())
                .setParameter("par", saisi.par().par().sujet()).setParameter("le", saisi.par().le()).executeUpdate();
    }
}
