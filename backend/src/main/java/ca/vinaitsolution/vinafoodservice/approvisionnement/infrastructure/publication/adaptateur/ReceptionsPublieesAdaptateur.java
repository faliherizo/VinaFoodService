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
 * Commandes envoyées et réceptions publiées : deux requêtes HQL paramétrées (ADR 0189) sous la RLS du tenant — en-têtes (commande et
 * réception), puis lignes avec le dernier constat de chaque denrée d'une réception attestée (livrée moins retournée).
 */
@Component
public class ReceptionsPublieesAdaptateur implements ReceptionsPubliees {

    static final String ENTETES = """
            select c.id, c.numero, c.siteId, c.fournisseurId, r.livreeLe, r.etat
            from CommandeJpa c left join ReceptionJpa r on r.locataireId = c.locataireId and r.commandeId = c.id
            where c.locataireId = :locataire and c.etat = 'ENVOYEE'\s""";
    static final String PAR_NUMERO = ENTETES + "and c.numero = :numero";
    static final String PAR_IDENTIFIANTS = ENTETES + "and c.id in (:commandes)";
    /** Quantité gardée au dernier constat de chaque denrée, par sous-requête corrélée au lieu d'une sous-requête limitée (ADR 0189). */
    static final String LIGNES = """
            select l.commandeId, l.denreeId, l.denreeNom, l.articleId, l.codeProduit, l.format, l.commandee, l.prix,
              k.quantiteLivree - k.quantiteRetournee
            from LigneCommandeJpa l left join ReceptionJpa r on r.locataireId = l.locataireId and r.commandeId = l.commandeId
            left join ConstatReceptionJpa k on k.locataireId = r.locataireId and k.receptionId = r.id and k.denreeId = l.denreeId
              and k.rang = (select max(d.rang) from ConstatReceptionJpa d
                where d.locataireId = r.locataireId and d.receptionId = r.id and d.denreeId = l.denreeId)
            where l.locataireId = :locataire and l.commandeId in (:commandes)
            order by l.commandeId, l.denreeNom, l.denreeId
            """;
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
        List<Object[]> entetes = entites.createQuery(PAR_NUMERO, Object[].class).setParameter("locataire", locataire.valeur())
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
        List<Object[]> entetes = entites.createQuery(PAR_IDENTIFIANTS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", List.copyOf(commandes)).getResultList();
        return assembler(locataire, entetes);
    }

    private List<CommandeRecuePublieeVue> assembler(LocataireId locataire, List<Object[]> entetes) {
        if (entetes.isEmpty()) {
            return List.of();
        }
        Map<UUID, Boolean> attestees = entetes.stream()
                .collect(Collectors.toMap(colonnes -> (UUID) colonnes[0], colonnes -> ATTESTEE.equals(colonnes[5])));
        List<Object[]> lignes = entites.createQuery(LIGNES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", List.copyOf(attestees.keySet())).getResultList();
        Map<UUID, List<CommandeRecuePublieeVue.Article>> articles = lignes.stream()
                .collect(Collectors.groupingBy(colonnes -> (UUID) colonnes[0],
                        Collectors.mapping(colonnes -> article(colonnes, attestees.get((UUID) colonnes[0])), Collectors.toList())));
        return entetes.stream().map(colonnes -> new CommandeRecuePublieeVue((UUID) colonnes[0],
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
