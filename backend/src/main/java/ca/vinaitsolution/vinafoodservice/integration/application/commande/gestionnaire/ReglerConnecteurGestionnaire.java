package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ReglerConnecteurCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ConnecteursDisponibles;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.FournisseurNonConnectable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Règle le connecteur d'un fournisseur (VF-28, ADR 0157) : fonction administrative valant pour tout le tenant (403 sinon), sur un
 * fournisseur du tenant (404 sinon), avec une stratégie offerte, une adresse dont l'hôte est autorisé (si la stratégie appelle le réseau)
 * et le seul nom d'un secret du coffre. Toutes les erreurs de saisie sont rendues ensemble. Consigné au journal de configuration.
 */
public class ReglerConnecteurGestionnaire {

    static final String CAPACITE_INCONNUE = "integration.echanges.capacite-inconnue";

    private final ConnecteurRepository connecteurs;
    private final ListeHotesAutorisesRepository hotes;
    private final FournisseursConnectables fournisseurs;
    private final Services services;

    /** Portée, stratégies offertes et horloge. */
    public record Services(PorteeEchanges portee, ConnecteursDisponibles disponibles, Horloge horloge) {
    }

    public ReglerConnecteurGestionnaire(ConnecteurRepository connecteurs, ListeHotesAutorisesRepository hotes,
                                        FournisseursConnectables fournisseurs, Services services) {
        this.connecteurs = connecteurs;
        this.hotes = hotes;
        this.fournisseurs = fournisseurs;
        this.services = services;
    }

    @ModificationConfiguration(domaine = "integration.connecteur.regler", objet = "fournisseur")
    public VersionEnregistreeVue traiter(ReglerConnecteurCommande commande) {
        services.portee().exigerToutLeTenant(PermissionIntegration.CONNECTER);
        if (fournisseurs.fournisseur(commande.locataire(), commande.fournisseur()).isEmpty()) {
            throw new FournisseurNonConnectable();
        }
        Connecteur.Reglage reglage = new Connecteur.Reglage(parametres(commande.saisie()), hotes.charger(commande.locataire()).hotes());
        Connecteur connecteur = Connecteur.regler(commande.locataire(), commande.fournisseur(), reglage,
                new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant()));
        connecteurs.enregistrer(connecteur, commande.versionLue());
        return new VersionEnregistreeVue(connecteur.revision().version().numero());
    }

    /** Chaque champ est construit par son objet valeur ; toutes les erreurs de saisie sont collectées avant de répondre. */
    private Connecteur.Parametres parametres(ReglerConnecteurCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeProtocole> protocole = erreurs.champ(() -> new CodeProtocole(saisie.protocole().orElse(null)));
        Optional<ConnecteurFournisseur> strategie = protocole.flatMap(code -> erreurs.champ(() -> services.disponibles().exiger(code)));
        Optional<AdresseConnecteur> adresse = texte(saisie.adresse()).flatMap(texte -> erreurs.champ(() -> new AdresseConnecteur(texte)));
        if (strategie.filter(ConnecteurFournisseur::exigeAdresse).isPresent() && texte(saisie.adresse()).isEmpty()) {
            erreurs.ajouter("adresse", ConnecteursDisponibles.ADRESSE_REQUISE);
        }
        Optional<ReferenceSecret> secret = texte(saisie.secret()).flatMap(texte -> erreurs.champ(() -> new ReferenceSecret(texte)));
        Optional<FrequenceTirage> frequence = erreurs.champ(() -> new FrequenceTirage(saisie.frequenceHeures().orElse(0)));
        Set<Capacite> capacites = capacites(saisie, erreurs);
        erreurs.verifier();
        Optional<Connecteur.Parametres> parametres = erreurs.champ(() -> new Connecteur.Parametres(protocole.orElseThrow(), adresse, secret,
                capacites, frequence.orElseThrow(), saisie.actif()));
        erreurs.verifier();
        return parametres.orElseThrow();
    }

    private static Optional<String> texte(Optional<String> saisie) {
        return saisie.map(String::strip).filter(texte -> !texte.isEmpty());
    }

    private static Set<Capacite> capacites(ReglerConnecteurCommande.Saisie saisie, ErreursValidation erreurs) {
        Set<Capacite> capacites = EnumSet.noneOf(Capacite.class);
        for (String texte : saisie.capacites()) {
            Arrays.stream(Capacite.values()).filter(capacite -> capacite.name().equals(texte)).findFirst()
                    .ifPresentOrElse(capacites::add, () -> erreurs.ajouter("capacites", CAPACITE_INCONNUE));
        }
        return capacites;
    }
}
