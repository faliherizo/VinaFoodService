package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.QuantitesEnAttente;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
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

/** Quantités en attente lues dans les commandes envoyées du site (une requête HQL agrégée par denrée), en unité principale. */
@Repository
public class QuantitesEnAttenteAdaptateur implements QuantitesEnAttente {

    /**
     * Commandes envoyées du site livrées entre aujourd'hui et la fin de la période (ADR 0122), quantité commandée × facteur de
     * l'article ; une commande dont la réception est attestée est soldée (VF-10, ADR 0130).
     */
    private static final String EN_ATTENTE = """
            select l.denreeId, sum(l.commandee * l.facteur) from LigneCommandeJpa l
            join CommandeJpa c on c.locataireId = l.locataireId and c.id = l.commandeId
            where c.locataireId = :locataire and c.siteId = :site and c.etat = 'ENVOYEE' and c.livraisonLe between :du and :au
            and l.denreeId in (:denrees) and not exists (select 1 from ReceptionJpa r
            where r.locataireId = c.locataireId and r.commandeId = c.id and r.etat = 'ATTESTEE')
            group by l.denreeId
            """;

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
        for (Object[] colonnes : entites.createQuery(EN_ATTENTE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.valeur()).setParameter("du", echeance.aujourdhui()).setParameter("au", echeance.periode().au())
                .setParameter("denrees", denrees.stream().map(DenreeId::valeur).toList()).getResultList()) {
            attendues.put(new DenreeId((UUID) colonnes[0]), (BigDecimal) colonnes[1]);
        }
        return attendues;
    }
}
