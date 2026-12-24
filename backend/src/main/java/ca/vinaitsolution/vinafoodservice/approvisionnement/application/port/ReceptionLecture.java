package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReceptionCommande;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Projections des réceptions du tenant (ADR 0003 : sans charger l'agrégat). */
public interface ReceptionLecture {

    /**
     * La dernière réception d'une commande, ses derniers constats, sa demande de remboursement, sa livraison (rang, reliquat, quantités
     * attendues, réceptions précédentes) et ses photos (VF-91) ; vide si elle n'est pas commencée.
     */
    Optional<ReceptionVue> reception(LocataireId locataire, CommandeId commande);

    /**
     * État de la réception des commandes d'une page (au plus une page de commandes), d'après la dernière réception de chacune ; une
     * commande sans réception est absente.
     */
    @LectureComposeeBornee(borne = "les commandes d'une page de la liste (≤ 100)")
    Map<CommandeId, EtatReceptionCommande> etats(LocataireId locataire, Set<CommandeId> commandes);
}
