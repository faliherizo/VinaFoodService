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
 * ses réceptions : jour de la livraison la plus récente, au moins une attestée, annulée ou non), puis lignes avec la quantité gardée
 * cumulée sur les réceptions attestées (dernier constat de chaque denrée de chacune, livrée moins retournée ; VF-91 : une réception
 * par livraison).
 */
@Component
public class ReceptionsPublieesAdaptateur implements ReceptionsPubliees {

    static final String ENTETES = """
            select c.id, c.numero, c.siteId, c.fournisseurId, max(r.livreeLe), sum(case when r.etat = 'ATTESTEE' then 1 else 0 end), c.etat
            from CommandeJpa c left join ReceptionJpa r on r.locataireId = c.locataireId and r.commandeId = c.id
            where c.locataireId = :locataire\s""";
    static final String GROUPEMENT = " group by c.id, c.numero, c.siteId, c.fournisseurId, c.etat";
    /** Une facture se rapproche d'une commande dont le bon vaut : envoyée ou confirmée (VF-92). */
    static final String PAR_NUMERO = ENTETES + "and c.etat in ('ENVOYEE', 'CONFIRMEE') and c.numero = :numero" + GROUPEMENT;
    /** Commandes émises, annulées après l'envoi comprises (la finance en libère l'engagement, VF-92). */
    static final String PAR_IDENTIFIANTS = ENTETES + "and c.envoyeeLe is not null and c.id in (:commandes)" + GROUPEMENT;
    /** Quantité gardée au dernier constat de chaque denrée, cumulée sur les réceptions attestées, par sous-requêtes corrélées (ADR 0189). */
    static final String LIGNES = """
            select l.commandeId, l.denreeId, l.denreeNom, l.articleId, l.codeProduit, l.format, l.commandee, l.prix,
              (select sum(k.quantiteLivree - k.quantiteRetournee) from ConstatReceptionJpa k
                join ReceptionJpa r on r.locataireId = k.locataireId and r.id = k.receptionId
                where r.locataireId = l.locataireId and r.commandeId = l.commandeId and r.etat = 'ATTESTEE' and k.denreeId = l.denreeId
                  and k.rang = (select max(d.rang) from ConstatReceptionJpa d
                    where d.locataireId = k.locataireId and d.receptionId = k.receptionId and d.denreeId = k.denreeId))
            from LigneCommandeJpa l
            where l.locataireId = :locataire and l.commandeId in (:commandes)
            order by l.commandeId, l.denreeNom, l.denreeId
            """;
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
                .collect(Collectors.toMap(colonnes -> (UUID) colonnes[0], ReceptionsPublieesAdaptateur::estAttestee));
        List<Object[]> lignes = entites.createQuery(LIGNES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", List.copyOf(attestees.keySet())).getResultList();
        Map<UUID, List<CommandeRecuePublieeVue.Article>> articles = lignes.stream()
                .collect(Collectors.groupingBy(colonnes -> (UUID) colonnes[0],
                        Collectors.mapping(colonnes -> article(colonnes, attestees.get((UUID) colonnes[0])), Collectors.toList())));
        return entetes.stream().map(colonnes -> new CommandeRecuePublieeVue((UUID) colonnes[0],
                (String) colonnes[1], new CommandeRecuePublieeVue.Destination((UUID) colonnes[2], (UUID) colonnes[3]),
                Optional.ofNullable((LocalDate) colonnes[4])
                        .map(jour -> new CommandeRecuePublieeVue.Livraison(jour, estAttestee(colonnes))),
                articles.getOrDefault((UUID) colonnes[0], List.of()), "ANNULEE".equals(colonnes[6]))).toList();
    }

    /** Nombre de réceptions attestées : la jointure externe rend au moins une ligne, la somme n'est jamais nulle. */
    private static boolean estAttestee(Object[] colonnes) {
        return ((Number) colonnes[5]).longValue() > 0;
    }

    private static CommandeRecuePublieeVue.Article article(Object[] colonnes, boolean estAttestee) {
        Optional<BigDecimal> gardee = estAttestee
                ? Optional.of(Optional.ofNullable((BigDecimal) colonnes[8]).orElse(BigDecimal.ZERO)) : Optional.empty();
        return new CommandeRecuePublieeVue.Article((UUID) colonnes[1], (String) colonnes[2],
                new CommandeRecuePublieeVue.Produit((UUID) colonnes[3], (String) colonnes[4], (String) colonnes[5]),
                (BigDecimal) colonnes[6], (BigDecimal) colonnes[7], gardee);
    }
}
