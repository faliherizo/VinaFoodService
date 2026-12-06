package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RecevoirAvisCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CommandesAttendues;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LectureAvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.application.service.AuthentificationAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.service.RapprochementAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SuiviEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisRecuVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAttendueVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeRechercheeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CommandeNonRattachee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.service.ComparaisonAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEcart;

import java.util.List;
import java.util.Optional;

/**
 * Reçoit un avis de livraison (EF-41, ADR 0158) : authentifié avant toute lecture du corps (401), validé contre son schéma (400), rattaché à
 * la commande envoyée à ce fournisseur (422), comparé à elle et conservé. Un avis déjà reçu (même fournisseur, même numéro) rend le premier
 * sans rien écrire. Tout avis authentifié est consigné au journal, accepté ou refusé.
 */
public class RecevoirAvisGestionnaire {

    static final String ECARTS = "integration.echanges.avis-ecarts";

    private final AuthentificationAvis authentification;
    private final Sources sources;
    private final Ecriture ecriture;

    /** Lecture du corps, commandes attendues et rapprochement. */
    public record Sources(LectureAvisLivraison lecture, CommandesAttendues commandes, RapprochementAvis rapprochement) {
    }

    /** Avis, journal, identifiants et horloge. */
    public record Ecriture(AvisLivraisonRepository avis, SuiviEchanges suivi, GenerateurIdentifiant generateur, Horloge horloge) {
    }

    public RecevoirAvisGestionnaire(AuthentificationAvis authentification, Sources sources, Ecriture ecriture) {
        this.authentification = authentification;
        this.sources = sources;
        this.ecriture = ecriture;
    }

    public AvisRecuVue traiter(RecevoirAvisCommande commande) {
        Connecteur connecteur = authentification.authentifier(commande);
        ContenuAvis contenu = lire(connecteur, commande.corps());
        Optional<AvisLivraison> deja = ecriture.avis().parNumero(connecteur.locataire(), connecteur.fournisseur(), contenu.numero());
        if (deja.isPresent()) {
            return accuse(deja.get(), true);
        }
        AvisLivraison avis = new AvisLivraison(new AvisLivraisonId(ecriture.generateur().nouveau()), connecteur.locataire(),
                rattacher(connecteur, contenu), contenu, ecriture.horloge().maintenant());
        if (!ecriture.avis().ajouter(avis)) {
            return accuse(ecriture.avis().parNumero(connecteur.locataire(), connecteur.fournisseur(), contenu.numero()).orElseThrow(), true);
        }
        AvisRecuVue accuse = accuse(avis, false);
        ecriture.suivi().consignerEntrant(connecteur, ResultatEchange.SUCCES, new Echange.Resume(contenu.lignes().size(), 0,
                Optional.of(ECARTS).filter(code -> !accuse.conforme()), Optional.of(contenu.numero().valeur())));
        return accuse;
    }

    private ContenuAvis lire(Connecteur connecteur, byte[] corps) {
        try {
            return sources.lecture().lire(corps);
        } catch (ValidationEchouee refus) {
            refuser(connecteur, refus.erreurs().getFirst().code(), Optional.empty());
            throw refus;
        }
    }

    private AvisLivraison.Rattachement rattacher(Connecteur connecteur, ContenuAvis contenu) {
        CommandeAttendueVue commande = sources.commandes().commande(connecteur.locataire(), new CommandeRechercheeVue(
                connecteur.fournisseur().valeur(), contenu.numeroCommande())).orElseGet(() -> {
                    refuser(connecteur, CommandeNonRattachee.CODE, Optional.of(contenu.numero().valeur()));
                    throw new CommandeNonRattachee();
                });
        return new AvisLivraison.Rattachement(connecteur.fournisseur(), commande.id(), commande.site());
    }

    private void refuser(Connecteur connecteur, String code, Optional<String> reference) {
        ecriture.suivi().consignerEntrant(connecteur, ResultatEchange.REFUSE, new Echange.Resume(0, 0, Optional.of(code), reference));
    }

    private AvisRecuVue accuse(AvisLivraison avis, boolean dejaRecu) {
        List<Ecart> ecarts = sources.rapprochement().comparer(avis);
        return new AvisRecuVue(avis.id().valeur(), ComparaisonAvis.estConforme(ecarts),
                (int) ecarts.stream().filter(ecart -> ecart.type() != TypeEcart.CONFORME).count(), dejaRecu);
    }
}
