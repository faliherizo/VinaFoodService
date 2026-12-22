package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compteur des numéros de transfert, une ligne par tenant et par année, en HQL (ADR 0189), même motif que les demandes : mise à jour
 * qui verrouille la ligne, création du premier rang de l'année sans effet si une création simultanée l'a devancée, relecture dans la
 * transaction de l'envoi. Un envoi refusé ensuite ne consomme aucun rang.
 */
@Repository
public class NumerosTransfertRepositoryAdaptateur implements NumerosTransfertRepository {

    private static final String AVANCER = """
            update CompteurTransfertJpa c set c.dernier = c.dernier + 1 where c.locataireId = :locataire and c.annee = :annee""";
    private static final String CREER = """
            insert into CompteurTransfertJpa (locataireId, annee, dernier) values (:locataire, :annee, 1)
            on conflict (locataireId, annee) do nothing""";
    private static final String DERNIER = """
            select c.dernier from CompteurTransfertJpa c where c.locataireId = :locataire and c.annee = :annee""";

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
        if (ecrire(AVANCER, locataire, annee) == 0) {
            if (ecrire(CREER, locataire, annee) == 1) {
                return 1;
            }
            ecrire(AVANCER, locataire, annee);
        }
        return entites.createQuery(DERNIER, Integer.class).setParameter("locataire", locataire.valeur()).setParameter("annee", annee)
                .getSingleResult();
    }

    private int ecrire(String requete, LocataireId locataire, int annee) {
        return entites.createQuery(requete).setParameter("locataire", locataire.valeur()).setParameter("annee", annee).executeUpdate();
    }
}
