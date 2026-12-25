package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ListerCommandesRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ListerReceptionsRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionResumeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AvancementReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Commandes envoyées visibles de l'utilisateur, paginées, avec l'état de leur réception (VF-10 ; reliquat, VF-91). */
public class ListerReceptionsGestionnaire {

    /** Commandes dont le bon vaut : envoyées ou confirmées (VF-92) ; une commande annulée ne se reçoit pas. */
    private static final Set<EtatCommandeFournisseur> EMISES = Set.of(EtatCommandeFournisseur.ENVOYEE, EtatCommandeFournisseur.CONFIRMEE);

    private final ListerCommandesGestionnaire commandes;
    private final ReceptionLecture receptions;

    public ListerReceptionsGestionnaire(ListerCommandesGestionnaire commandes, ReceptionLecture receptions) {
        this.commandes = commandes;
        this.receptions = receptions;
    }

    public Page<ReceptionResumeVue> traiter(ListerReceptionsRequete requete) {
        Page<CommandeVue> envoyees = commandes.traiter(new ListerCommandesRequete(requete.locataire(), new CriteresCommandes.Filtres(
                requete.site(), requete.fournisseur(), EMISES, Optional.empty()), requete.pagination()));
        Map<CommandeId, AvancementReception> etats = receptions.etats(requete.locataire(), envoyees.elements().stream()
                .map(commande -> new CommandeId(commande.id())).collect(Collectors.toSet()));
        return envoyees.convertir(commande -> new ReceptionResumeVue(commande, Optional.ofNullable(etats.get(new CommandeId(commande.id())))
                .orElse(AvancementReception.A_RECEVOIR).name()));
    }
}
