package ca.vinaitsolution.vinafoodservice.integration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CadencesComptables;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Connecteur financier du tenant (VF-27, EF-56, ENF-04 ; ADR 0161) : un au plus par tenant, vers la plateforme d'intégration du
 * système comptable — jamais un appel point à point. Donnée du tenant (ADR 0005) : stratégie, adresse de l'API et du point de jeton
 * OAuth 2.0 (hôtes autorisés du tenant), nom du secret client au coffre, échanges assurés, cadences et activation. Version 0 : jamais
 * réglé ; chaque réglage se fait sur la version lue (ADR 0040).
 */
public record ConnecteurComptable(LocataireId locataire, Parametres parametres, Revision revision) {

    public static final String CAPACITES_VIDES = "integration.comptable.capacites-vides";
    public static final String SECRET_REQUIS = "integration.comptable.secret-requis";
    public static final String JETON_REQUIS = "integration.comptable.jeton-requis";
    public static final String CADENCE_SANS_ECHANGE = "integration.comptable.cadence-sans-echange";

    /** Adresses de l'API et du point de jeton, et nom du secret client : toutes vides pour une stratégie sans réseau. */
    public record Acces(Optional<AdresseConnecteur> adresse, Optional<AdresseConnecteur> jeton, Optional<ReferenceSecret> secret) {

        public static final Acces SANS_RESEAU = new Acces(Optional.empty(), Optional.empty(), Optional.empty());

        public Acces {
            Objects.requireNonNull(adresse, "adresse");
            Objects.requireNonNull(jeton, "jeton");
            Objects.requireNonNull(secret, "secret");
        }
    }

    /**
     * Réglage : stratégie, accès, échanges assurés (au moins un), cadences et activation. Une API exige son point de jeton et son
     * secret ; une cadence exige l'échange qu'elle planifie. Toutes les erreurs sont rendues ensemble.
     */
    public record Parametres(CodeProtocole protocole, Acces acces, Set<CapaciteComptable> capacites, CadencesComptables cadences,
                             boolean actif) {

        public Parametres {
            Objects.requireNonNull(protocole, "protocole");
            Objects.requireNonNull(acces, "acces");
            Objects.requireNonNull(cadences, "cadences");
            capacites = capacites == null || capacites.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(capacites));
            List<ErreurChamp> erreurs = erreurs(acces, capacites, cadences);
            if (!erreurs.isEmpty()) {
                throw new ValidationEchouee(erreurs);
            }
        }

        private static List<ErreurChamp> erreurs(Acces acces, Set<CapaciteComptable> capacites, CadencesComptables cadences) {
            List<ErreurChamp> erreurs = new ArrayList<>();
            if (capacites.isEmpty()) {
                erreurs.add(new ErreurChamp("capacites", CAPACITES_VIDES));
            }
            if (acces.adresse().isPresent() && acces.jeton().isEmpty()) {
                erreurs.add(new ErreurChamp("jeton", JETON_REQUIS));
            }
            if (acces.adresse().isPresent() && acces.secret().isEmpty()) {
                erreurs.add(new ErreurChamp("secret", SECRET_REQUIS));
            }
            erreurs.addAll(cadencesSansEchange(capacites, cadences));
            return erreurs;
        }

        private static List<ErreurChamp> cadencesSansEchange(Set<CapaciteComptable> capacites, CadencesComptables cadences) {
            List<ErreurChamp> erreurs = new ArrayList<>();
            if (cadences.budgets().heures() > 0 && !capacites.contains(CapaciteComptable.BUDGETS)) {
                erreurs.add(new ErreurChamp("frequenceBudgetsHeures", CADENCE_SANS_ECHANGE));
            }
            if (cadences.factures().heures() > 0 && !capacites.contains(CapaciteComptable.FACTURES)
                    && !capacites.contains(CapaciteComptable.PAIEMENTS)) {
                erreurs.add(new ErreurChamp("frequenceFacturesHeures", CADENCE_SANS_ECHANGE));
            }
            return erreurs;
        }
    }

    public ConnecteurComptable {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(revision, "revision");
    }

    /** Paramètres admis contre les hôtes autorisés du tenant : l'adresse de l'API et celle du point de jeton. */
    public record Reglage(Parametres parametres, HotesAutorises hotes) {

        public Reglage {
            Objects.requireNonNull(parametres, "parametres");
            Objects.requireNonNull(hotes, "hotes");
            parametres.acces().adresse().ifPresent(hotes::exiger);
            if (parametres.acces().jeton().filter(jeton -> !hotes.permet(jeton.hote())).isPresent()) {
                throw ValidationEchouee.surLeChamp("jeton", HotesAutorises.NON_AUTORISE);
            }
        }
    }

    public static ConnecteurComptable regler(LocataireId locataire, Reglage reglage, Modification modification) {
        return new ConnecteurComptable(locataire, reglage.parametres(), new Revision(modification.versionLue().suivante(),
                Optional.of(modification.auteur()), modification.le()));
    }

    /** Le connecteur est actif et assure cet échange. */
    public boolean assure(CapaciteComptable capacite) {
        return parametres.actif() && parametres.capacites().contains(capacite);
    }
}
