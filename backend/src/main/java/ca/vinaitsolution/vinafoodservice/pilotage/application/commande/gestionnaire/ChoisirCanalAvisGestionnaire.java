package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CourrielsNominatifs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.ChoisirCanalAvisCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AdresseCourrielInconnue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LangueAvis;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Canal de mes avis d'alertes (VF-59, ADR 0186) : les avis restent dans l'application ; le résumé par courriel exige le
 * consentement explicite de la personne et une adresse nominative connue de son compte. Renoncer au courriel retire le consentement.
 */
public class ChoisirCanalAvisGestionnaire {

    public static final String CHOIX_REQUIS = "pilotage.avis.courriel.choix-requis";
    public static final String CONSENTEMENT_REQUIS = "pilotage.avis.courriel.consentement-requis";
    public static final String LANGUE_INCONNUE = "pilotage.avis.courriel.langue-inconnue";

    private final CanauxCourrielAvisRepository canaux;
    private final CourrielsNominatifs courriels;
    private final GenerateurIdentifiant identifiants;
    private final Horloge horloge;

    public ChoisirCanalAvisGestionnaire(CanauxCourrielAvisRepository canaux, CourrielsNominatifs courriels, GenerateurIdentifiant identifiants,
                                        Horloge horloge) {
        this.canaux = Objects.requireNonNull(canaux, "canaux");
        this.courriels = Objects.requireNonNull(courriels, "courriels");
        this.identifiants = Objects.requireNonNull(identifiants, "identifiants");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * @throws ValidationEchouee       sur {@code courriel} absent, {@code consentement} non coché ou {@code langue} inconnue
     * @throws AdresseCourrielInconnue si le compte de la personne n'a pas d'adresse nominative
     */
    public void traiter(ChoisirCanalAvisCommande commande) {
        ChoisirCanalAvisCommande.Choix choix = commande.choix();
        if (choix.courriel() == null) {
            throw ValidationEchouee.surLeChamp("courriel", CHOIX_REQUIS);
        }
        Instant le = horloge.maintenant();
        Optional<CanalCourrielAvis> existant = canaux.charger(commande.locataire(), commande.personne().sujet());
        if (!choix.courriel()) {
            existant.ifPresent(canal -> {
                canal.retirer(le);
                canaux.enregistrer(canal);
            });
            return;
        }
        LangueAvis langue = langue(choix.langue());
        if (!Boolean.TRUE.equals(choix.consentement())) {
            throw ValidationEchouee.surLeChamp("consentement", CONSENTEMENT_REQUIS);
        }
        if (courriels.courriel(commande.locataire(), commande.personne()).isEmpty()) {
            throw new AdresseCourrielInconnue();
        }
        CanalCourrielAvis canal = existant.orElseGet(() -> CanalCourrielAvis.applicationSeulement(identifiants.nouveau(),
                commande.locataire(), commande.personne().sujet()));
        canal.consentir(le, langue);
        canaux.enregistrer(canal);
    }

    private static LangueAvis langue(String etiquette) {
        if (etiquette == null) {
            return LangueAvis.DEFAUT;
        }
        return LangueAvis.parEtiquette(etiquette).orElseThrow(() -> ValidationEchouee.surLeChamp("langue", LANGUE_INCONNUE));
    }
}
