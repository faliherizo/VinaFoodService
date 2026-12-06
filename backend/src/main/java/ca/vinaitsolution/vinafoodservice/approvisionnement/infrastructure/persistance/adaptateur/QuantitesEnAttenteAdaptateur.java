package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.QuantitesEnAttente;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.sql.ApprovisionnementSql;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Quantités en attente lues dans les commandes envoyées du site (une requête agrégée par denrée), en unité principale. */
@Repository
public class QuantitesEnAttenteAdaptateur implements QuantitesEnAttente {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public QuantitesEnAttenteAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<DenreeId, BigDecimal> enAttente(LocataireId locataire, SiteId site, Set<DenreeId> denrees, Echeance echeance) {
        Map<DenreeId, BigDecimal> attendues = new HashMap<>();
        if (denrees.isEmpty() || echeance.periode().au().isBefore(echeance.aujourdhui())) {
            return attendues;
        }
        portee.appliquer(locataire);
        for (Object resultat : entites.createNativeQuery(ApprovisionnementSql.EN_ATTENTE).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.valeur()).setParameter("du", echeance.aujourdhui()).setParameter("au", echeance.periode().au())
                .setParameter("denrees", denrees.stream().map(DenreeId::valeur).toList()).getResultList()) {
            Object[] colonnes = (Object[]) resultat;
            attendues.put(new DenreeId((UUID) colonnes[0]), (BigDecimal) colonnes[1]);
        }
        return attendues;
    }
}
