package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Prévisionnels hebdomadaires saisis (HQL, ADR 0189) : journal en ajout seul, la saisie la plus récente fait foi. */
@Repository
public class PrevisionnelRepositoryAdaptateur implements PrevisionnelRepository {

    private static final String INSERTION = """
            insert into PrevisionnelSaisiJpa (locataireId, siteId, lundi, semaine, montant, saisiPar, saisiLe, prestataireId)
            values (:locataire, :site, :lundi, :semaine, :montant, :par, :le, :prestataire)""";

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
        entites.createQuery(INSERTION).setParameter("locataire", locataire.valeur())
                .setParameter("site", saisi.site().valeur()).setParameter("lundi", saisi.semaine().du())
                .setParameter("semaine", saisi.semaine().toString()).setParameter("montant", saisi.montant())
                .setParameter("par", saisi.par().par().sujet()).setParameter("le", saisi.par().le())
                .setParameter("prestataire", saisi.prestataire().map(PrestataireId::valeur).orElse(null)).executeUpdate();
    }
}
