package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ReglerConnecteurComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ConnecteursDisponibles;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PasserellesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CadencesComptables;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;

import java.time.Instant;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Règle le connecteur financier du tenant (VF-27, ADR 0161) : fonction administrative valant pour tout le tenant (403 sinon), avec une
 * stratégie offerte, des adresses dont les hôtes sont autorisés (si la stratégie appelle le réseau) et le seul nom du secret client au
 * coffre. Toutes les erreurs de saisie sont rendues ensemble. Chaque donnée planifiée est chargée au prochain passage. Consigné au
 * journal de configuration.
 */
public class ReglerConnecteurComptableGestionnaire {

    static final String CAPACITE_INCONNUE = "integration.comptable.capacite-inconnue";

    private final ConnecteurComptableRepository connecteurs;
    private final ListeHotesAutorisesRepository hotes;
    private final Services services;

    /** Portée, stratégies offertes et horloge. */
    public record Services(PorteeEchanges portee, PasserellesComptables passerelles, Horloge horloge) {
    }

    public ReglerConnecteurComptableGestionnaire(ConnecteurComptableRepository connecteurs, ListeHotesAutorisesRepository hotes,
                                                 Services services) {
        this.connecteurs = connecteurs;
        this.hotes = hotes;
        this.services = services;
    }

    @ModificationConfiguration(domaine = "integration.connecteur-financier.regler")
    public VersionEnregistreeVue traiter(ReglerConnecteurComptableCommande commande) {
        services.portee().exigerToutLeTenant(PermissionIntegration.CONNECTER);
        ConnecteurComptable.Reglage reglage = new ConnecteurComptable.Reglage(parametres(commande.saisie()),
                hotes.charger(commande.locataire()).hotes());
        Instant maintenant = services.horloge().maintenant();
        ConnecteurComptable connecteur = ConnecteurComptable.regler(commande.locataire(), reglage,
                new Modification(commande.versionLue(), commande.auteur(), maintenant));
        connecteurs.enregistrer(connecteur, commande.versionLue());
        for (TypeChargement type : TypeChargement.values()) {
            boolean planifie = connecteur.assure(type.capacite()) && connecteur.parametres().cadences().de(type).heures() > 0;
            connecteurs.programmerChargement(commande.locataire(), type, planifie ? Optional.of(maintenant) : Optional.empty());
        }
        return new VersionEnregistreeVue(connecteur.revision().version().numero());
    }

    /** Chaque champ est construit par son objet valeur ; toutes les erreurs de saisie sont collectées avant de répondre. */
    private ConnecteurComptable.Parametres parametres(ReglerConnecteurComptableCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeProtocole> protocole = erreurs.champ(() -> new CodeProtocole(saisie.protocole().orElse(null)));
        Optional<PasserelleComptable> strategie = protocole.flatMap(code -> erreurs.champ(() -> services.passerelles().exiger(code)));
        Optional<AdresseConnecteur> adresse = texte(saisie.adresse()).flatMap(texte -> erreurs.champ(() -> new AdresseConnecteur(texte)));
        if (strategie.filter(PasserelleComptable::exigeAdresse).isPresent() && texte(saisie.adresse()).isEmpty()) {
            erreurs.ajouter("adresse", ConnecteursDisponibles.ADRESSE_REQUISE);
        }
        Optional<AdresseConnecteur> jeton = texte(saisie.jeton()).flatMap(texte -> champ(erreurs, "jeton", AdresseConnecteur.INVALIDE,
                () -> new AdresseConnecteur(texte)));
        Optional<ReferenceSecret> secret = texte(saisie.secret()).flatMap(texte -> erreurs.champ(() -> new ReferenceSecret(texte)));
        Optional<FrequenceTirage> budgets = champ(erreurs, "frequenceBudgetsHeures", FrequenceTirage.INVALIDE,
                () -> new FrequenceTirage(saisie.cadences().budgetsHeures().orElse(0)));
        Optional<FrequenceTirage> factures = champ(erreurs, "frequenceFacturesHeures", FrequenceTirage.INVALIDE,
                () -> new FrequenceTirage(saisie.cadences().facturesHeures().orElse(0)));
        Set<CapaciteComptable> capacites = capacites(saisie, erreurs);
        erreurs.verifier();
        return new ConnecteurComptable.Parametres(protocole.orElseThrow(), new ConnecteurComptable.Acces(adresse, jeton, secret), capacites,
                new CadencesComptables(budgets.orElseThrow(), factures.orElseThrow()), saisie.actif());
    }

    /** Valeur construite, ou erreur portée au champ de la saisie (l'objet valeur nomme son champ générique). */
    private static <T> Optional<T> champ(ErreursValidation erreurs, String nom, String code, Supplier<T> construction) {
        try {
            return Optional.of(construction.get());
        } catch (ValidationEchouee invalide) {
            erreurs.ajouter(nom, code);
            return Optional.empty();
        }
    }

    private static Optional<String> texte(Optional<String> saisie) {
        return saisie.map(String::strip).filter(texte -> !texte.isEmpty());
    }

    private static Set<CapaciteComptable> capacites(ReglerConnecteurComptableCommande.Saisie saisie, ErreursValidation erreurs) {
        Set<CapaciteComptable> capacites = EnumSet.noneOf(CapaciteComptable.class);
        for (String texte : saisie.capacites()) {
            Arrays.stream(CapaciteComptable.values()).filter(capacite -> capacite.name().equals(texte)).findFirst()
                    .ifPresentOrElse(capacites::add, () -> erreurs.ajouter("capacites", CAPACITE_INCONNUE));
        }
        return capacites;
    }
}
