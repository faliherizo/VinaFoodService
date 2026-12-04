package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.sql.TarificationSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Prix en vigueur des articles à une date, lus dans l'historique en ajout seul ({@link TarificationSql#PRIX_EN_VIGUEUR}). */
@Component
public class PrixEnVigueurAdaptateur implements PrixEnVigueur {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PrixEnVigueurAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<ArticleId, Montant> prix(LocataireId locataire, Set<ArticleId> articles, LocalDate jour) {
        if (articles.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        @SuppressWarnings("unchecked")
        List<Object[]> lignes = entites.createNativeQuery(TarificationSql.PRIX_EN_VIGUEUR)
                .setParameter("locataire", locataire.valeur())
                .setParameter("articles", articles.stream().map(ArticleId::valeur).toList())
                .setParameter("jour", jour).getResultList();
        return lignes.stream().collect(Collectors.toMap(ligne -> new ArticleId((UUID) ligne[0]),
                ligne -> new Montant((BigDecimal) ligne[1])));
    }
}
