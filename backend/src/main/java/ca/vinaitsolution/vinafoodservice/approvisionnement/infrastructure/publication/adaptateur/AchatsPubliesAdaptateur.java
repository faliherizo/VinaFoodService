package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.AchatsPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AchatPublieVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implémente le port publié : une requête HQL au texte fixe et paramétrée (ADR 0189) joint la réception attestée, sa commande, ses
 * lignes et le dernier constat de chaque article (rang le plus élevé, par sous-requête corrélée au lieu d'une jointure latérale), puis
 * agrège les montants gardés. Un produit d'une autre denrée accepté à la place (VF-91) compte sous sa denrée, à son prix (saisi, sinon
 * convenu). La RLS isole le tenant, la requête le filtre aussi.
 */
@Component
public class AchatsPubliesAdaptateur implements AchatsPublies {

    static final String ACHATS = """
            select new ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AchatPublieVue(c.siteId, c.fournisseurId,
              coalesce(k.substitutDenreeId, l.denreeId), max(coalesce(k.substitutNom, l.denreeNom)),
              sum((k.quantiteLivree - k.quantiteRetournee) * coalesce(k.prixSubstitution, k.substitutPrix, l.prix)))
            from ReceptionJpa r join CommandeJpa c on c.locataireId = r.locataireId and c.id = r.commandeId
            join LigneCommandeJpa l on l.locataireId = c.locataireId and l.commandeId = c.id
            join ConstatReceptionJpa k on k.locataireId = r.locataireId and k.receptionId = r.id and k.denreeId = l.denreeId
            where r.locataireId = :locataire and r.etat = 'ATTESTEE' and c.siteId in (:sites) and r.livreeLe between :du and :au
              and k.rang = (select max(d.rang) from ConstatReceptionJpa d
                where d.locataireId = k.locataireId and d.receptionId = k.receptionId and d.denreeId = k.denreeId)
            group by c.siteId, c.fournisseurId, coalesce(k.substitutDenreeId, l.denreeId)
            order by c.siteId, c.fournisseurId, coalesce(k.substitutDenreeId, l.denreeId)
            """;

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public AchatsPubliesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée ; ≤ 20 000 agrégats (site, fournisseur, denrée) + 1")
    public List<AchatPublieVue> achats(LocataireId locataire, Demande demande) {
        if (demande.sites().isEmpty() || demande.au().isBefore(demande.du())) {
            return List.of();
        }
        portee.appliquer(locataire);
        return entites.createQuery(ACHATS, AchatPublieVue.class).setParameter("locataire", locataire.valeur())
                .setParameter("sites", List.copyOf(demande.sites())).setParameter("du", demande.du()).setParameter("au", demande.au())
                .setMaxResults(ACHATS_MAX + 1).getResultList();
    }
}
