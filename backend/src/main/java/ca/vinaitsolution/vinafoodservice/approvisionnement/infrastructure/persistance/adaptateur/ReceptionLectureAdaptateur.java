package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.PhotoConstatVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReceptionCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifSoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Reliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.PhotoConstatDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ArticleAttenduJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.DemandeRemboursementJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ReceptionJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur.ReceptionPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;
import java.util.stream.Collectors;

/** Projections des réceptions en JPA et HQL dans la portée du tenant (ADR 0003, 0189) ; la dernière réception de chaque commande fait foi. */
@Repository
public class ReceptionLectureAdaptateur implements ReceptionLecture {

    private static final String ETATS = """
            select r.commandeId, r.etat, r.reliquat from ReceptionJpa r where r.locataireId = :locataire and r.commandeId in (:commandes)
              and r.rang = (select max(d.rang) from ReceptionJpa d where d.locataireId = r.locataireId and d.commandeId = r.commandeId)
            """;

    private final ReceptionRepositoryAdaptateur.Depots depots;
    private final PhotoConstatDepot photos;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ReceptionLectureAdaptateur(ReceptionRepositoryAdaptateur.Depots depots, PhotoConstatDepot photos, EntityManager entites,
                                      PorteeLocataire portee) {
        this.depots = depots;
        this.photos = photos;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReceptionVue> reception(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        return depots.receptions().deLaCommande(locataire.valeur(), commande.valeur())
                .map(entete -> vue(locataire, commande, entete.reception()));
    }

    private ReceptionVue vue(LocataireId locataire, CommandeId commande, ReceptionJpa ligne) {
        List<ConstatSaisi> constats = depots.constats().derniers(locataire.valeur(), ligne.id()).stream()
                .map(ReceptionPersistanceMappeur::constat).toList();
        ReceptionVue.Suivi suivi = new ReceptionVue.Suivi(EtatReception.valueOf(ligne.etat()), ligne.version(),
                new Acte(new Acteur(ligne.commenceePar()), ligne.commenceeLe()), attestee(ligne));
        List<PhotoConstatVue> jointes = photos.findByLocataireIdAndReceptionIdOrderByDenreeIdAscDeposeeLeAscIdAsc(locataire.valeur(),
                ligne.id()).stream().map(photo -> new PhotoConstatVue(photo.id(), photo.article().denreeId(), photo.fichier().typeMedia(),
                photo.fichier().taille(), photo.depot().le())).toList();
        return new ReceptionVue(ligne.id(), new ReceptionVue.Bon(ligne.bon().numero(), ligne.bon().livreLe()), suivi, constats,
                remboursement(locataire, ligne.id()), livraison(locataire, commande, ligne), jointes);
    }

    /** Rang, reliquat et son solde, quantités attendues d'une réception suivante et réceptions précédentes (VF-91). */
    private ReceptionVue.Livraison livraison(LocataireId locataire, CommandeId commande, ReceptionJpa ligne) {
        int rang = ligne.bon().rang();
        ReceptionJpa.Reliquat reliquat = ligne.reliquat();
        Optional<SoldeReliquat> solde = Optional.ofNullable(reliquat.par()).map(par -> new SoldeReliquat(
                new MotifSoldeReliquat(reliquat.motif()), new Acte(new Acteur(par), reliquat.le())));
        Optional<Map<DenreeId, BigDecimal>> attendues = rang == 1 ? Optional.empty()
                : Optional.of(depots.attendus().suivantes().findByLocataireIdAndReceptionId(locataire.valeur(), ligne.id()).stream()
                        .collect(Collectors.toMap(article -> new DenreeId(article.denreeId()), ArticleAttenduJpa::quantite)));
        List<ReceptionVue.Precedente> precedentes = rang == 1 ? List.of()
                : depots.receptions().precedentes(locataire.valeur(), commande.valeur(), rang).stream()
                        .map(precedente -> new ReceptionVue.Precedente(precedente.bon().rang(),
                                new ReceptionVue.Bon(precedente.bon().numero(), precedente.bon().livreLe()), attestee(precedente)))
                        .toList();
        return new ReceptionVue.Livraison(rang, Reliquat.valueOf(reliquat.etat()), solde, attendues, precedentes);
    }

    private static Optional<Acte> attestee(ReceptionJpa ligne) {
        return Optional.ofNullable(ligne.attesteePar()).map(par -> new Acte(new Acteur(par), ligne.attesteeLe()));
    }

    private Optional<ReceptionVue.RemboursementVue> remboursement(LocataireId locataire, UUID reception) {
        return depots.remboursements().findByLocataireIdAndReceptionId(locataire.valeur(), reception).map(demande -> {
            List<RetourFournisseur> retours = depots.remboursements().retours(locataire.valeur(), demande.id()).stream()
                    .map(ReceptionPersistanceMappeur::retour).toList();
            DemandeRemboursementJpa.Montant montant = demande.montant();
            return new ReceptionVue.RemboursementVue(montant.numero(), montant.montant(), demande.emiseLe(), retours);
        });
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "les commandes d'une page de la liste (≤ 100)")
    public Map<CommandeId, EtatReceptionCommande> etats(LocataireId locataire, Set<CommandeId> commandes) {
        Map<CommandeId, EtatReceptionCommande> etats = new HashMap<>();
        if (commandes.isEmpty()) {
            return etats;
        }
        portee.appliquer(locataire);
        for (Object[] colonnes : entites.createQuery(ETATS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", commandes.stream().map(CommandeId::valeur).toList()).getResultList()) {
            etats.put(new CommandeId((UUID) colonnes[0]), EtatReceptionCommande.de(EtatReception.valueOf((String) colonnes[1]),
                    Reliquat.valueOf((String) colonnes[2])));
        }
        return etats;
    }
}
