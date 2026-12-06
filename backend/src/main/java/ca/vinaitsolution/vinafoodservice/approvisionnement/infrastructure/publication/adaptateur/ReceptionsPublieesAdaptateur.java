package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsPubliees;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeRecuePublieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Commandes envoyées et réceptions publiées : deux requêtes natives paramétrées sous la RLS du tenant — en-têtes (commande et
 * réception), puis lignes avec le dernier constat de chaque denrée d'une réception attestée (livrée moins retournée).
 */
@Component
public class ReceptionsPublieesAdaptateur implements ReceptionsPubliees {

    static final String ENTETES = "SELECT c.id, c.numero, c.site_id, c.fournisseur_id, r.livree_le, r.etat "
            + "FROM approvisionnement.commande c LEFT JOIN approvisionnement.reception r "
            + "ON r.locataire_id = c.locataire_id AND r.commande_id = c.id "
            + "WHERE c.locataire_id = :locataire AND c.etat = 'ENVOYEE' ";
    static final String PAR_NUMERO = ENTETES + "AND c.numero = :numero";
    static final String PAR_IDENTIFIANTS = ENTETES + "AND c.id IN (:commandes)";
    static final String LIGNES = "SELECT l.commande_id, l.denree_id, l.denree_nom, l.article_id, l.code_produit, l.format, l.commandee, "
            + "l.prix, (SELECT k.quantite_livree - k.quantite_retournee FROM approvisionnement.constat_reception k "
            + "JOIN approvisionnement.reception r ON r.locataire_id = k.locataire_id AND r.id = k.reception_id "
            + "WHERE r.locataire_id = l.locataire_id AND r.commande_id = l.commande_id AND k.denree_id = l.denree_id "
            + "ORDER BY k.rang DESC LIMIT 1) FROM approvisionnement.ligne_commande l "
            + "WHERE l.locataire_id = :locataire AND l.commande_id IN (:commandes) ORDER BY l.commande_id, l.denree_nom, l.denree_id";
    private static final String ATTESTEE = "ATTESTEE";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ReceptionsPublieesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CommandeRecuePublieeVue> commande(LocataireId locataire, String numero) {
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(PAR_NUMERO).setParameter("locataire", locataire.valeur())
                .setParameter("numero", numero).getResultList();
        return assembler(locataire, entetes).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 300 commandes ; deux requêtes, en-têtes puis lignes (≤ 300 × 200)")
    public List<CommandeRecuePublieeVue> commandes(LocataireId locataire, Set<UUID> commandes) {
        if (commandes.size() > COMMANDES_MAX) {
            throw new IllegalArgumentException("au plus " + COMMANDES_MAX + " commandes par lecture des réceptions");
        }
        if (commandes.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(PAR_IDENTIFIANTS).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", List.copyOf(commandes)).getResultList();
        return assembler(locataire, entetes);
    }

    private List<CommandeRecuePublieeVue> assembler(LocataireId locataire, List<?> entetes) {
        if (entetes.isEmpty()) {
            return List.of();
        }
        Map<UUID, Boolean> attestees = entetes.stream().map(Object[].class::cast)
                .collect(Collectors.toMap(colonnes -> (UUID) colonnes[0], colonnes -> ATTESTEE.equals(colonnes[5])));
        List<?> lignes = entites.createNativeQuery(LIGNES).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", List.copyOf(attestees.keySet())).getResultList();
        Map<UUID, List<CommandeRecuePublieeVue.Article>> articles = lignes.stream().map(Object[].class::cast)
                .collect(Collectors.groupingBy(colonnes -> (UUID) colonnes[0],
                        Collectors.mapping(colonnes -> article(colonnes, attestees.get((UUID) colonnes[0])), Collectors.toList())));
        return entetes.stream().map(Object[].class::cast).map(colonnes -> new CommandeRecuePublieeVue((UUID) colonnes[0],
                (String) colonnes[1], new CommandeRecuePublieeVue.Destination((UUID) colonnes[2], (UUID) colonnes[3]),
                Optional.ofNullable((LocalDate) colonnes[4])
                        .map(jour -> new CommandeRecuePublieeVue.Livraison(jour, ATTESTEE.equals(colonnes[5]))),
                articles.getOrDefault((UUID) colonnes[0], List.of()))).toList();
    }

    private static CommandeRecuePublieeVue.Article article(Object[] colonnes, boolean estAttestee) {
        Optional<BigDecimal> gardee = estAttestee
                ? Optional.of(Optional.ofNullable((BigDecimal) colonnes[8]).orElse(BigDecimal.ZERO)) : Optional.empty();
        return new CommandeRecuePublieeVue.Article((UUID) colonnes[1], (String) colonnes[2],
                new CommandeRecuePublieeVue.Produit((UUID) colonnes[3], (String) colonnes[4], (String) colonnes[5]),
                (BigDecimal) colonnes[6], (BigDecimal) colonnes[7], gardee);
    }
}
