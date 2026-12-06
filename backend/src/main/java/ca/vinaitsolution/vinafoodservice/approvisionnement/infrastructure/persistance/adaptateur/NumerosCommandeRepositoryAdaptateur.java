package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.sql.ApprovisionnementSql;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compteur des numéros de commande : insertion ou incrément atomique de la ligne (tenant, année), qui sérialise deux préparations
 * simultanées. Le rang est réservé dans sa propre transaction : une préparation qui échoue ensuite laisse un rang inutilisé (trou
 * admis, jamais un doublon).
 */
@Repository
public class NumerosCommandeRepositoryAdaptateur implements NumerosCommandeRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public NumerosCommandeRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public int prochain(LocataireId locataire, int annee) {
        portee.appliquer(locataire);
        return ((Number) entites.createNativeQuery(ApprovisionnementSql.PROCHAIN_NUMERO).setParameter("locataire", locataire.valeur())
                .setParameter("annee", annee).getSingleResult()).intValue();
    }
}
