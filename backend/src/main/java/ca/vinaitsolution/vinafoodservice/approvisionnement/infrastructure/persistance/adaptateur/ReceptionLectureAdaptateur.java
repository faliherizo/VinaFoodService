package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur.ReceptionPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.sql.ReceptionSql;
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
import java.util.Set;
import java.util.UUID;

/** Projections des réceptions par requêtes natives dans la portée du tenant (ADR 0003). */
@Repository
public class ReceptionLectureAdaptateur implements ReceptionLecture {

    private static final String LOCATAIRE = "locataire";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ReceptionLectureAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReceptionVue> reception(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(ReceptionSql.RECEPTION).setParameter(LOCATAIRE, locataire.valeur())
                .setParameter("commande", commande.valeur()).getResultList();
        return entetes.stream().findFirst().map(ligne -> vue(locataire, (Object[]) ligne));
    }

    private ReceptionVue vue(LocataireId locataire, Object[] colonnes) {
        UUID id = (UUID) colonnes[0];
        List<ConstatSaisi> constats = entites.createNativeQuery(ReceptionSql.DERNIERS_CONSTATS).setParameter(LOCATAIRE, locataire.valeur())
                .setParameter("reception", id).getResultList().stream()
                .map(ligne -> ReceptionPersistanceMappeur.constat((Object[]) ligne)).toList();
        ReceptionVue.Suivi suivi = new ReceptionVue.Suivi(EtatReception.valueOf((String) colonnes[3]), ((Number) colonnes[4]).longValue(),
                new Acte(new Acteur((String) colonnes[5]), ReceptionPersistanceMappeur.instant(colonnes[6])),
                Optional.ofNullable((String) colonnes[9]).map(par -> new Acte(new Acteur(par), ReceptionPersistanceMappeur.instant(colonnes[10]))));
        return new ReceptionVue(id, new ReceptionVue.Bon((String) colonnes[1], ReceptionPersistanceMappeur.jour(colonnes[2])), suivi,
                constats, remboursement(locataire, id));
    }

    private Optional<ReceptionVue.RemboursementVue> remboursement(LocataireId locataire, UUID reception) {
        List<?> demandes = entites.createNativeQuery(ReceptionSql.DEMANDE).setParameter(LOCATAIRE, locataire.valeur())
                .setParameter("reception", reception).getResultList();
        return demandes.stream().findFirst().map(ligne -> {
            Object[] colonnes = (Object[]) ligne;
            List<RetourFournisseur> retours = entites.createNativeQuery(ReceptionSql.RETOURS).setParameter(LOCATAIRE, locataire.valeur())
                    .setParameter("demande", colonnes[0]).getResultList().stream()
                    .map(retour -> ReceptionPersistanceMappeur.retour((Object[]) retour)).toList();
            return new ReceptionVue.RemboursementVue((String) colonnes[1], (BigDecimal) colonnes[2],
                    ReceptionPersistanceMappeur.instant(colonnes[3]), retours);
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
        for (Object resultat : entites.createNativeQuery(ReceptionSql.ETATS).setParameter(LOCATAIRE, locataire.valeur())
                .setParameter("commandes", commandes.stream().map(CommandeId::valeur).toList()).getResultList()) {
            Object[] colonnes = (Object[]) resultat;
            etats.put(new CommandeId((UUID) colonnes[0]), EtatReception.valueOf((String) colonnes[1]));
        }
        return etats;
    }
}
