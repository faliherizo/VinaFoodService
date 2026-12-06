package ca.vinaitsolution.vinafoodservice.integration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Connecteur d'un fournisseur (VF-28, ADR 0157) : donnée du tenant, un au plus par fournisseur. Il désigne la stratégie d'échange, l'adresse
 * de l'API (hôte autorisé du tenant), le nom du secret au coffre, les échanges assurés et la fréquence du tirage des prix. Version 0 :
 * jamais réglé ; chaque réglage se fait sur la version lue (ADR 0040).
 */
public record Connecteur(LocataireId locataire, FournisseurId fournisseur, Parametres parametres, Revision revision) {

    public static final String CAPACITES_VIDES = "integration.echanges.capacites-vides";
    public static final String SECRET_REQUIS = "integration.echanges.secret-requis";
    public static final String FREQUENCE_SANS_PRIX = "integration.echanges.frequence-sans-prix";

    /**
     * Réglage : stratégie, adresse (facultative pour une stratégie sans réseau), secret, échanges assurés (au moins un), fréquence et
     * activation. Recevoir des avis exige un secret, qui signe chaque avis ; une fréquence exige le tirage des prix.
     */
    public record Parametres(CodeProtocole protocole, Optional<AdresseConnecteur> adresse, Optional<ReferenceSecret> secret,
                             Set<Capacite> capacites, FrequenceTirage frequence, boolean actif) {

        public Parametres {
            Objects.requireNonNull(protocole, "protocole");
            Objects.requireNonNull(adresse, "adresse");
            Objects.requireNonNull(secret, "secret");
            Objects.requireNonNull(frequence, "frequence");
            if (capacites == null || capacites.isEmpty()) {
                throw ValidationEchouee.surLeChamp("capacites", CAPACITES_VIDES);
            }
            capacites = Set.copyOf(EnumSet.copyOf(capacites));
            if (capacites.contains(Capacite.AVIS) && secret.isEmpty()) {
                throw ValidationEchouee.surLeChamp("secret", SECRET_REQUIS);
            }
            if (frequence.heures() > 0 && !capacites.contains(Capacite.PRIX)) {
                throw ValidationEchouee.surLeChamp("frequenceHeures", FREQUENCE_SANS_PRIX);
            }
        }
    }

    public Connecteur {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(revision, "revision");
    }

    /**
     * Paramètres admis contre les hôtes autorisés du tenant : un réglage n'existe que si son adresse nomme un hôte autorisé.
     *
     * @throws ValidationEchouee sur le champ {@code adresse} si l'hôte n'est pas autorisé
     */
    public record Reglage(Parametres parametres, HotesAutorises hotes) {
        public Reglage {
            Objects.requireNonNull(parametres, "parametres");
            Objects.requireNonNull(hotes, "hotes");
            parametres.adresse().ifPresent(hotes::exiger);
        }
    }

    /** Connecteur réglé sur la version lue, à partir d'un réglage admis contre les hôtes autorisés. */
    public static Connecteur regler(LocataireId locataire, FournisseurId fournisseur, Reglage reglage, Modification modification) {
        return new Connecteur(locataire, fournisseur, reglage.parametres(), new Revision(modification.versionLue().suivante(),
                Optional.of(modification.auteur()), modification.le()));
    }

    /** Le connecteur est actif et assure cet échange. */
    public boolean assure(Capacite capacite) {
        return parametres.actif() && parametres.capacites().contains(capacite);
    }
}
