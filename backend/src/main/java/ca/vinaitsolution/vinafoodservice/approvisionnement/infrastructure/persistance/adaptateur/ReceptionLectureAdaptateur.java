package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Projections des réceptions en JPA et HQL dans la portée du tenant (ADR 0003, 0189). */
@Repository
public class ReceptionLectureAdaptateur implements ReceptionLecture {

    private static final String ETATS = """
            select r.commandeId, r.etat from ReceptionJpa r where r.locataireId = :locataire and r.commandeId in (:commandes)
            """;

    private final ReceptionRepositoryAdaptateur.Depots depots;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ReceptionLectureAdaptateur(ReceptionRepositoryAdaptateur.Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.depots = depots;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReceptionVue> reception(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        return depots.receptions().deLaCommande(locataire.valeur(), commande.valeur()).map(entete -> vue(locataire, entete.reception()));
    }

    private ReceptionVue vue(LocataireId locataire, ReceptionJpa ligne) {
        List<ConstatSaisi> constats = depots.constats().derniers(locataire.valeur(), ligne.id()).stream()
                .map(ReceptionPersistanceMappeur::constat).toList();
        ReceptionVue.Suivi suivi = new ReceptionVue.Suivi(EtatReception.valueOf(ligne.etat()), ligne.version(),
                new Acte(new Acteur(ligne.commenceePar()), ligne.commenceeLe()),
                Optional.ofNullable(ligne.attesteePar()).map(par -> new Acte(new Acteur(par), ligne.attesteeLe())));
        return new ReceptionVue(ligne.id(), new ReceptionVue.Bon(ligne.bon().numero(), ligne.bon().livreLe()), suivi, constats,
                remboursement(locataire, ligne.id()));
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
    public Map<CommandeId, EtatReception> etats(LocataireId locataire, Set<CommandeId> commandes) {
        Map<CommandeId, EtatReception> etats = new HashMap<>();
        if (commandes.isEmpty()) {
            return etats;
        }
        portee.appliquer(locataire);
        for (Object[] colonnes : entites.createQuery(ETATS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", commandes.stream().map(CommandeId::valeur).toList()).getResultList()) {
            etats.put(new CommandeId((UUID) colonnes[0]), EtatReception.valueOf((String) colonnes[1]));
        }
        return etats;
    }
}
