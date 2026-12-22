package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CompterCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.CompterGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Prise en cours d'un site lue en HQL (ADR 0189) sous la RLS du tenant ; le compte rejoué passe par la commande du module. Avant de compter, la ligne
 * est relue : comptée par une autre personne après la lecture de la tablette, elle est rendue en conflit (ADR 0102), jamais écrasée.
 */
@Component
public class ComptesHorsLigneAdaptateur implements ComptesHorsLigne {

    static final String PRISE = """
            select p.id, p.commenceeLe from PriseJpa p where p.locataireId = :locataire and p.siteId = :site and p.etat = :enCours""";
    static final String LIGNES = """
            select l.denreeId, l.quantite, l.compteeLe from LigneComptageJpa l
            where l.locataireId = :locataire and l.priseId = :prise order by l.denreeId""";
    static final String COMPTE = """
            select l.compteePar, l.compteeLe from LigneComptageJpa l
            where l.locataireId = :locataire and l.priseId = :prise and l.denreeId = :denree and l.compteeLe is not null""";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final DenreesInventaire denrees;
    private final CompterGestionnaire comptes;

    public ComptesHorsLigneAdaptateur(EntityManager entites, PorteeLocataire portee, DenreesInventaire denrees,
                                      CompterGestionnaire comptes) {
        this.entites = entites;
        this.portee = portee;
        this.denrees = denrees;
        this.comptes = comptes;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "une prise en cours au plus par site ; ses lignes (≤ 6 000 denrées)")
    public Optional<PriseHorsLigneVue> priseEnCours(LocataireId locataire, String siteId) {
        Optional<UUID> site = identifiant(siteId);
        if (site.isEmpty()) {
            return Optional.empty();
        }
        portee.appliquer(locataire);
        List<Object[]> prises = entites.createQuery(PRISE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.get()).setParameter("enCours", EtatPrise.EN_COURS.name()).getResultList();
        return prises.stream().findFirst().map(colonnes -> new PriseHorsLigneVue((UUID) colonnes[0], (Instant) colonnes[1],
                lignes(locataire, (UUID) colonnes[0])));
    }

    @Override
    @Transactional
    public void compter(LocataireId locataire, Compte compte, Acteur auteur) {
        portee.appliquer(locataire);
        List<Object[]> inscrits = entites.createQuery(COMPTE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("prise", compte.priseId()).setParameter("denree", compte.denreeId()).getResultList();
        inscrits.stream()
                .filter(colonnes -> !auteur.sujet().equals(colonnes[0]))
                .filter(colonnes -> compte.luLe().map(((Instant) colonnes[1])::isAfter).orElse(true))
                .findFirst().ifPresent(colonnes -> {
                    throw new ModificationConcurrente(Optional.of((String) colonnes[0]), (Instant) colonnes[1]);
                });
        Quantite quantite = compte.quantite();
        comptes.traiter(new CompterCommande(locataire, new PriseId(compte.priseId()), new CompterCommande.Saisie(
                new DenreeId(compte.denreeId()), new QuantiteSaisie(quantite.valeur(), quantite.uniteId().map(UniteId::new)),
                quantite.estConfirmee()), auteur));
    }

    private List<PriseHorsLigneVue.LigneHorsLigne> lignes(LocataireId locataire, UUID prise) {
        List<Object[]> lignes = entites.createQuery(LIGNES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("prise", prise).getResultList();
        Map<DenreeId, DenreeInventaireVue> connues = denrees.denrees(locataire, lignes.stream()
                .map(colonnes -> new DenreeId((UUID) colonnes[0])).collect(Collectors.toSet()));
        return lignes.stream().filter(colonnes -> connues.containsKey(new DenreeId((UUID) colonnes[0]))).map(colonnes -> {
            DenreeInventaireVue denree = connues.get(new DenreeId((UUID) colonnes[0]));
            return new PriseHorsLigneVue.LigneHorsLigne(denree.id(), denree.nom(), denree.conversions().unitePrincipale().valeur(),
                    Optional.ofNullable((BigDecimal) colonnes[1]), Optional.ofNullable((Instant) colonnes[2]));
        }).sorted(Comparator.comparing(PriseHorsLigneVue.LigneHorsLigne::denreeNom)).toList();
    }

    private static Optional<UUID> identifiant(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException mauvais) {
            return Optional.empty();
        }
    }
}
