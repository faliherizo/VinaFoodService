package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixConvenusPublies;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.PrixConvenuPublieVue;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixConvenuJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Prix convenus d'un contrat, dans l'ordre de leur ajout (ADR 0009) ; au plus 500 par contrat. */
public interface PrixConvenuDepot extends Repository<PrixConvenuJpa, PrixConvenuJpa.Cle> {

    List<PrixConvenuJpa> findByLocataireIdAndContratIdOrderByRang(UUID locataireId, UUID contratId);

    /**
     * Prix convenus publiés (VF-21) : pour chaque article, le contrat du fournisseur qui dessert le site au jour, de début le plus
     * récent, puis de plus petit numéro (puis d'identifiant, pour un ordre total).
     */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.tarification.application.vue.PrixConvenuPublieVue(r.articleId, r.prix,
              r.tolerance, r.contratId, r.numero)
            from (select p.articleId as articleId, p.prix as prix, p.tolerance as tolerance, c.id as contratId, c.numero as numero,
                    row_number() over (partition by p.articleId order by c.debut desc, c.numero, c.id) as ordre
                  from PrixConvenuJpa p
                  join ContratJpa c on c.locataireId = p.locataireId and c.id = p.contratId
                  join SiteContratJpa s on s.locataireId = c.locataireId and s.contratId = c.id
                  where p.locataireId = :locataire and c.fournisseurId = :#{#achat.fournisseur()} and s.siteId = :#{#achat.site()}
                    and c.debut <= :#{#achat.jour()} and c.fin >= :#{#achat.jour()} and p.articleId in :articles) r
            where r.ordre = 1""")
    List<PrixConvenuPublieVue> publies(@Param("locataire") UUID locataire, @Param("achat") PrixConvenusPublies.Achat achat,
                                       @Param("articles") Collection<UUID> articles);
}
