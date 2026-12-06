package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.FinanceSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compteur des numéros de transfert : insertion ou incrément atomique de la ligne (tenant, année), qui sérialise deux envois
 * simultanés. Le rang est pris dans la transaction de l'envoi : un envoi refusé ensuite ne consomme aucun rang.
 */
@Repository
public class NumerosTransfertRepositoryAdaptateur implements NumerosTransfertRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public NumerosTransfertRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public int prochain(LocataireId locataire, int annee) {
        portee.appliquer(locataire);
        return ((Number) entites.createNativeQuery(FinanceSql.PROCHAIN_NUMERO).setParameter("locataire", locataire.valeur())
                .setParameter("annee", annee).getSingleResult()).intValue();
    }
}
