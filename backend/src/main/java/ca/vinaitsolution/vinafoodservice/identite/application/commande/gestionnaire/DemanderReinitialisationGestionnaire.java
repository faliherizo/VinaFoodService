package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DemanderReinitialisationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.EmettreLienReinitialisationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal.CompteTrouve;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;

/**
 * « Mot de passe oublié » (DV-4.7, VM-02 CA-5) : un lien part seulement vers un compte local d'un utilisateur actif, dans un tenant où
 * la connexion locale est active ; jamais deux à moins d'une minute (le lien en cours n'est pas invalidé), ni au-delà du quota de liens
 * du compte. La demande se termine toujours normalement : aucune issue, pas même une panne, ne doit distinguer un compte existant
 * d'un compte inconnu (la réponse est 202 dans tous les cas).
 */
public class DemanderReinitialisationGestionnaire {

    private final CodesLocataires codes;
    private final RechercheCompteLocal recherche;
    private final LienReinitialisationRepository liens;
    private final Emission emission;

    /** Émission du lien, quota de liens par compte et horloge. */
    public record Emission(EmettreLienReinitialisationGestionnaire emettre, LimiteDebit limite, Horloge horloge) {
    }

    public DemanderReinitialisationGestionnaire(CodesLocataires codes, RechercheCompteLocal recherche, LienReinitialisationRepository liens,
                                                Emission emission) {
        this.codes = codes;
        this.recherche = recherche;
        this.liens = liens;
        this.emission = emission;
    }

    public void traiter(DemanderReinitialisationCommande commande) {
        try {
            demander(commande);
        } catch (RuntimeException ignoree) {
            // Anti-énumération : une issue différente (500) n'apparaîtrait que pour un compte réel ; l'envoi journalise ses échecs.
            return;
        }
    }

    private void demander(DemanderReinitialisationCommande commande) {
        codes.actifParCode(commande.organisation().valeur())
                .ifPresent(locataire -> recherche.rechercher(locataire, commande.identifiant())
                        .filter(trouve -> !aUnLienRecent(locataire, trouve) && quotaDuCompteDisponible(locataire, trouve))
                        .ifPresent(trouve -> emission.emettre().traiter(new EmettreLienReinitialisationCommande(commande.organisation(),
                                trouve.compte(), trouve.parametres().validiteLien()))));
    }

    private boolean aUnLienRecent(LocataireId locataire, CompteTrouve trouve) {
        return liens.duCompte(locataire, trouve.utilisateur().id()).filter(lien -> lien.estRecent(emission.horloge().maintenant()))
                .isPresent();
    }

    private boolean quotaDuCompteDisponible(LocataireId locataire, CompteTrouve trouve) {
        return emission.limite().consommer(new CleDebit(CleDebit.Portee.LIENS_DU_COMPTE,
                locataire.valeur() + "/" + trouve.utilisateur().id().valeur())).isEmpty();
    }
}
