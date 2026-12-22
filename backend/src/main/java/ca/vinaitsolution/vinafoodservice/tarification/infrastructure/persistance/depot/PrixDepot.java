package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.enregistrement.PrixEnVigueurEnregistrement;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Historique des prix en ajout seul (ADR 0112), lu en HQL (ADR 0189). */
public interface PrixDepot extends Repository<PrixJpa, PrixJpa.Cle> {

    /**
     * Pour chaque article, le dernier prix entré en vigueur au plus tard ce jour-là ; à date égale, le dernier ajouté (rang attribué par
     * la base). Index {@code prix_en_vigueur_ix}.
     */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.enregistrement.PrixEnVigueurEnregistrement(
              r.articleId, r.montant)
            from (select p.articleId as articleId, p.montant as montant,
                    row_number() over (partition by p.articleId order by p.enVigueurLe desc, p.rang desc) as ordre
                  from PrixJpa p where p.locataireId = :locataire and p.articleId in :articles and p.enVigueurLe <= :jour) r
            where r.ordre = 1""")
    List<PrixEnVigueurEnregistrement> enVigueur(@Param("locataire") UUID locataire, @Param("articles") Collection<UUID> articles,
                                                @Param("jour") LocalDate jour);
}
