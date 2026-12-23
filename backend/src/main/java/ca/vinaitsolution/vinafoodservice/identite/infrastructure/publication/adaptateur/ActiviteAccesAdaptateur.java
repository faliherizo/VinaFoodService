package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ActiviteAcces;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Activité d'un sujet lue au journal des accès (ADR 0196) en une requête HQL, sous la portée du tenant ; se joint à la transaction
 * de la détection. L'index partiel {@code journal_acces_sujet_ix (locataire_id, sujet,
 * horodatage DESC)} sert la lecture : tenant et sujet par égalité, fenêtre (24 heures au plus) par intervalle.
 */
@Component
public class ActiviteAccesAdaptateur implements ActiviteAcces {

    static final String CONSTAT = """
            select count(j), min(j.horodatage) from JournalAccesJpa j
            where j.locataireId = :locataire and j.horodatage >= :depuis and j.sujet = :sujet and j.nature in :natures""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ActiviteAccesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Constat constater(LocataireId locataire, String sujet, ActiviteAccesConsignee.Genre genre, Instant depuis) {
        portee.appliquer(locataire);
        Object[] ligne = entites.createQuery(CONSTAT, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("depuis", depuis).setParameter("sujet", sujet)
                .setParameter("natures", EvenementAcces.natures(genre).stream().map(Enum::name).toList()).getSingleResult();
        return new Constat((Long) ligne[0], Optional.ofNullable((Instant) ligne[1]));
    }
}
