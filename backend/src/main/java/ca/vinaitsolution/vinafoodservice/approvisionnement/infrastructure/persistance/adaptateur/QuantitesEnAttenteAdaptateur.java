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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Quantités en attente lues dans les commandes envoyées du site, en unité principale : deux requêtes HQL aux mêmes filtres (lignes,
 * puis quantités livrées des réceptions attestées), le reliquat de chaque ligne calculé ici (VF-91).
 */
@Repository
public class QuantitesEnAttenteAdaptateur implements QuantitesEnAttente {

    /**
     * Commandes envoyées du site livrées entre aujourd'hui et la fin de la période (ADR 0122) : une commande dont une réception attestée
     * ne laisse aucun reliquat attendu (reçue, ou reliquat soldé) n'attend plus rien (VF-10, VF-91, ADR 0130).
     */
    private static final String COMMANDES = """
            from LigneCommandeJpa l join CommandeJpa c on c.locataireId = l.locataireId and c.id = l.commandeId
            where c.locataireId = :locataire and c.siteId = :site and c.etat in ('ENVOYEE', 'CONFIRMEE') and c.livraisonLe between :du and :au
            and l.denreeId in (:denrees) and not exists (select 1 from ReceptionJpa r
            where r.locataireId = c.locataireId and r.commandeId = c.id and r.etat = 'ATTESTEE' and r.reliquat <> 'ATTENDU')
            """;
    /** Lignes en attente : commande, denrée, quantité commandée et facteur de l'article. */
    private static final String LIGNES = "select l.commandeId, l.denreeId, l.commandee, l.facteur " + COMMANDES;
    /** Quantité livrée au dernier constat de chaque denrée, cumulée sur les réceptions attestées des mêmes commandes. */
    private static final String LIVREES = """
            select l.commandeId, l.denreeId, sum(k.quantiteLivree)
            from ConstatReceptionJpa k join ReceptionJpa x on x.locataireId = k.locataireId and x.id = k.receptionId
            join LigneCommandeJpa l on l.locataireId = x.locataireId and l.commandeId = x.commandeId and l.denreeId = k.denreeId
            join CommandeJpa c on c.locataireId = l.locataireId and c.id = l.commandeId
            where x.etat = 'ATTESTEE' and k.rang = (select max(d.rang) from ConstatReceptionJpa d
              where d.locataireId = k.locataireId and d.receptionId = k.receptionId and d.denreeId = k.denreeId)
            and c.locataireId = :locataire and c.siteId = :site and c.etat in ('ENVOYEE', 'CONFIRMEE') and c.livraisonLe between :du and :au
            and l.denreeId in (:denrees) and not exists (select 1 from ReceptionJpa r
            where r.locataireId = c.locataireId and r.commandeId = c.id and r.etat = 'ATTESTEE' and r.reliquat <> 'ATTENDU')
            group by l.commandeId, l.denreeId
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
        Filtre filtre = new Filtre(locataire, site, denrees, echeance);
        Map<List<UUID>, BigDecimal> livrees = new HashMap<>();
        for (Object[] colonnes : requete(LIVREES, filtre)) {
            livrees.put(List.of((UUID) colonnes[0], (UUID) colonnes[1]), (BigDecimal) colonnes[2]);
        }
        for (Object[] colonnes : requete(LIGNES, filtre)) {
            BigDecimal livree = livrees.getOrDefault(List.of((UUID) colonnes[0], (UUID) colonnes[1]), BigDecimal.ZERO);
            BigDecimal reliquat = ((BigDecimal) colonnes[2]).subtract(livree).max(BigDecimal.ZERO).multiply((BigDecimal) colonnes[3]);
            attendues.merge(new DenreeId((UUID) colonnes[1]), reliquat, BigDecimal::add);
        }
        return attendues;
    }

    /** Mêmes filtres pour les deux requêtes : tenant, site, denrées et échéance. */
    private record Filtre(LocataireId locataire, SiteId site, Set<DenreeId> denrees, Echeance echeance) {
    }

    private List<Object[]> requete(String texte, Filtre filtre) {
        return entites.createQuery(texte, Object[].class).setParameter("locataire", filtre.locataire().valeur())
                .setParameter("site", filtre.site().valeur()).setParameter("du", filtre.echeance().aujourdhui())
                .setParameter("au", filtre.echeance().periode().au())
                .setParameter("denrees", filtre.denrees().stream().map(DenreeId::valeur).toList()).getResultList();
    }
}
