package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerteId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.AvisAlertesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AvisAlerteJpa;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.sql.AbonnementsAlertesSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Avis d'alertes (VF-50, ADR 0178) : insertion idempotente par la clé unique {@code (locataire_id, cle, destinataire)} ; seule la
 * lecture se modifie, et seulement par son destinataire. Un avis d'un type que le logiciel ne connaît plus n'est pas rendu.
 */
@Repository
public class AvisAlertesAdaptateur implements AvisAlertesRepository, AvisAlertesLecture {

    private final AvisAlertesDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public AvisAlertesAdaptateur(AvisAlertesDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public List<AvisAlerte> emettre(LocataireId locataire, List<AvisAlerte> avis) {
        portee.appliquer(locataire);
        return avis.stream().filter(emis -> entites.createNativeQuery(AbonnementsAlertesSql.INSERTION_AVIS)
                .setParameter("locataire", locataire.valeur()).setParameter("id", emis.id()).setParameter("destinataire", emis.destinataire())
                .setParameter("cle", emis.objet().cle()).setParameter("type", emis.objet().type().name())
                .setParameter("site", emis.objet().site()).setParameter("le", emis.emisLe()).executeUpdate() == 1).toList();
    }

    @Override
    @Transactional
    public boolean marquerLu(LocataireId locataire, AvisAlerteId avis, String destinataire, Instant le) {
        portee.appliquer(locataire);
        return entites.createNativeQuery(AbonnementsAlertesSql.LECTURE_AVIS).setParameter("locataire", locataire.valeur())
                .setParameter("id", avis.valeur()).setParameter("destinataire", destinataire).setParameter("le", le).executeUpdate() == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AvisAlerte> avis(LocataireId locataire, String destinataire, Pagination pagination) {
        portee.appliquer(locataire);
        List<AvisAlerte> lus = depot.page(locataire.valeur(), destinataire, pagination.taille(), pagination.decalage()).stream()
                .flatMap(ligne -> avis(ligne).stream()).toList();
        return new Page<>(lus, pagination.page(), pagination.taille(), depot.countByLocataireIdAndDestinataire(locataire.valeur(), destinataire));
    }

    @Override
    @Transactional(readOnly = true)
    public long nonLus(LocataireId locataire, String destinataire) {
        portee.appliquer(locataire);
        return depot.countByLocataireIdAndDestinataireAndLuLeIsNull(locataire.valeur(), destinataire);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> avisees(LocataireId locataire, String destinataire, Set<String> cles) {
        if (cles.size() > CLES_MAX) {
            throw new IllegalArgumentException("au plus " + CLES_MAX + " clés d'alerte par lecture : " + cles.size());
        }
        if (cles.isEmpty()) {
            return Set.of();
        }
        portee.appliquer(locataire);
        return Set.copyOf(depot.avisees(locataire.valeur(), destinataire, cles));
    }

    private static Optional<AvisAlerte> avis(AvisAlerteJpa ligne) {
        return TypeAlerte.parNom(ligne.type()).map(type -> new AvisAlerte(ligne.id(), ligne.destinataire(),
                new AvisAlerte.Objet(ligne.cle(), type, ligne.siteId()), ligne.emisLe(), Optional.ofNullable(ligne.luLe())));
    }
}
