package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Réceptions en mémoire, écrites et lues : mêmes refus et mêmes projections que l'adaptateur PostgreSQL (contrat partagé). */
public final class ReceptionRepositoryMemoire implements ReceptionRepository, ReceptionLecture {

    private final Map<CommandeId, Reception> receptions = new LinkedHashMap<>();
    private final Map<CommandeId, ReceptionVue.RemboursementVue> demandes = new HashMap<>();

    @Override
    public void ajouter(Reception reception) {
        CommandeId commande = reception.entete().origine().commande();
        if (receptions.containsKey(commande)) {
            throw new IllegalStateException("Une seule réception par commande");
        }
        receptions.put(commande, copie(reception));
    }

    @Override
    public Optional<Reception> charger(LocataireId locataire, CommandeId commande) {
        return Optional.ofNullable(receptions.get(commande)).filter(trouvee -> trouvee.locataire().equals(locataire))
                .map(ReceptionRepositoryMemoire::copie);
    }

    @Override
    public void enregistrer(Reception reception, VersionAgregat versionLue) {
        CommandeId commande = reception.entete().origine().commande();
        Reception courante = receptions.get(commande);
        if (!courante.revision().version().equals(versionLue)) {
            throw courante.revision().concurrente();
        }
        receptions.put(commande, copie(reception));
        reception.nouvelleAttestation().ifPresent(attestation -> attestation.demande().ifPresent(demande -> demandes.put(commande,
                new ReceptionVue.RemboursementVue(demande.numero().valeur(), demande.montant(), attestation.par().le(), demande.retours()))));
    }

    @Override
    public Optional<ReceptionVue> reception(LocataireId locataire, CommandeId commande) {
        return charger(locataire, commande).map(reception -> new ReceptionVue(reception.id().valeur(),
                new ReceptionVue.Bon(reception.entete().bon().numero().numero(), reception.entete().bon().livreLe()),
                new ReceptionVue.Suivi(reception.etat(), reception.revision().version().numero(), reception.entete().commencee(),
                        reception.suivi().attestee()), reception.suivi().constats(), Optional.ofNullable(demandes.get(commande))));
    }

    @Override
    public Map<CommandeId, EtatReception> etats(LocataireId locataire, Set<CommandeId> commandes) {
        Map<CommandeId, EtatReception> etats = new HashMap<>();
        commandes.forEach(commande -> charger(locataire, commande).ifPresent(reception -> etats.put(commande, reception.etat())));
        return etats;
    }

    /** Copie indépendante : l'agrégat relu n'a ni constat ni attestation « nouveaux ». */
    private static Reception copie(Reception reception) {
        return new Reception(reception.id(), reception.locataire(), reception.entete(), reception.suivi());
    }
}
