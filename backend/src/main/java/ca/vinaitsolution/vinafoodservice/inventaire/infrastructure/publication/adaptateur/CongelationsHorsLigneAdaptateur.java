package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CongelerCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.RetirerCongelationCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.CongelerGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.RetirerCongelationGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.CongelationsSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.ReferencesCongelationRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.CongelationsSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.ReferencesCongelationGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferencesCongelationVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeProduitCongele;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Registre de congélation d'un site lu par les requêtes du module ; chaque saisie rejouée passe par sa commande. Avant une sortie, les
 * sorties du surplus congelé sont relues : une sortie d'une autre personne après la lecture de la tablette rend la saisie en conflit
 * (ADR 0168), jamais appliquée en aveugle.
 */
public class CongelationsHorsLigneAdaptateur implements CongelationsHorsLigne {

    static final String SORTIE_CONCURRENTE = """
            select r.auteur, r.retireLe from RetraitCongelationJpa r
            where r.locataireId = :locataire and r.congelationId = :congelation and r.auteur <> :auteur order by r.retireLe desc""";

    private final Lectures lectures;
    private final Commandes commandes;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Requêtes du module : références de la saisie et registre du site. */
    public record Lectures(ReferencesCongelationGestionnaire references, CongelationsSiteGestionnaire registre) {

        public Lectures {
            Objects.requireNonNull(references, "references");
            Objects.requireNonNull(registre, "registre");
        }
    }

    /** Commandes du module auxquelles les saisies sont déléguées. */
    public record Commandes(CongelerGestionnaire congeler, RetirerCongelationGestionnaire retirer) {

        public Commandes {
            Objects.requireNonNull(congeler, "congeler");
            Objects.requireNonNull(retirer, "retirer");
        }
    }

    public CongelationsHorsLigneAdaptateur(Lectures lectures, Commandes commandes, EntityManager entites, PorteeLocataire portee) {
        this.lectures = lectures;
        this.commandes = commandes;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "un site : durées du tenant ; ≤ 100 surplus congelables ; ≤ 100 surplus au congélateur")
    public CongelationHorsLigneVue registre(LocataireId locataire, String siteId) {
        SiteId site = new SiteId(UUID.fromString(siteId));
        ReferencesCongelationVue references = lectures.references().traiter(new ReferencesCongelationRequete(locataire, site));
        List<CongelationLueVue> registre = lectures.registre().traiter(new CongelationsSiteRequete(locataire, site, false,
                new Pagination(1, Pagination.TAILLE_MAXIMALE))).elements().stream().map(CongelationVue::congelation).toList();
        return new CongelationHorsLigneVue(
                references.durees().stream().map(duree -> new CongelationHorsLigneVue.Duree(duree.id(), duree.code())).toList(),
                references.surplus().stream().map(congelable -> new CongelationHorsLigneVue.SurplusCongelable(congelable.surplus().id(),
                        congelable.surplus().nomMets(), congelable.surplus().jour(), congelable.portionsCongelables())).toList(),
                registre.stream().filter(lue -> lue.produit().type() == TypeProduitCongele.SURPLUS)
                        .map(lue -> new CongelationHorsLigneVue.SurplusCongele(lue.id(), lue.produit().nom(), lue.quantites().restante(),
                                lue.conservation().utiliserAuPlusTard(), lue.emplacement().nomLieu())).toList());
    }

    @Override
    @Transactional
    public void congeler(LocataireId locataire, Congelation congelation, Acteur auteur) {
        Rangement rangement = congelation.rangement();
        commandes.congeler().traiter(new CongelerCommande(locataire, new SiteId(congelation.siteId()), new CongelerCommande.Produit(
                Optional.of(new SurplusId(congelation.surplusId())), Optional.empty(), Optional.empty(),
                new QuantiteSaisie(congelation.portions(), Optional.empty())), new CongelerCommande.Rangement(rangement.congeleLe(),
                rangement.dureeId().map(DureeId::new), rangement.lieuId().map(LieuId::new), rangement.precision()), auteur));
    }

    @Override
    @Transactional
    public void sortir(LocataireId locataire, Sortie sortie, Acteur auteur) {
        portee.appliquer(locataire);
        List<Object[]> concurrentes = entites.createQuery(SORTIE_CONCURRENTE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("congelation", sortie.congelationId()).setParameter("auteur", auteur.sujet()).setMaxResults(1).getResultList();
        concurrentes.stream()
                .filter(colonnes -> sortie.luLe().map(((Instant) colonnes[1])::isAfter).orElse(true))
                .findFirst().ifPresent(colonnes -> {
                    throw new ModificationConcurrente(Optional.of((String) colonnes[0]), (Instant) colonnes[1]);
                });
        commandes.retirer().traiter(new RetirerCongelationCommande(locataire, new CongelationId(sortie.congelationId()), sortie.portions(),
                auteur));
    }
}
