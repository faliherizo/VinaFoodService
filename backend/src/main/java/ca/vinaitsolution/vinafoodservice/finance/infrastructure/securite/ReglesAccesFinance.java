package ca.vinaitsolution.vinafoodservice.finance.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module finance (ADR 0007) ; la portée d'organisation filtre chaque site (ADR 0101) : l'émetteur pour
 * envoyer et décider, le bénéficiaire pour recevoir, l'un ou l'autre pour lire. Contrôle des prix facturés (VF-21) : le fournisseur
 * rattaché ne détient que la lecture, filtrée sur ses factures et ses demandes émises. Budgets (VF-22) : la lecture, la saisie et
 * l'approbation sont séparées ; le gérant prestataire saisit le prévisionnel hebdomadaire de ses sites ; les seuils d'alerte relèvent
 * du paramétrage. VF-41 : l'export du contrôle et la lecture des pièces jointes suivent la lecture du contrôle, leur dépôt sa saisie ;
 * la file de reprise des imputations budgétaires relève du paramétrage (fonction administrative). VF-44 : le référentiel des taux de
 * change (lecture et ajout) relève du paramétrage ; les paramètres (seuil, devise de tenue) se lisent aussi avec ce droit. VF-46
 * (ADR 0174) : la réponse à une demande admet la consignation par l'acheteur ou la réponse du fournisseur rattaché, sur ses seules
 * demandes émises.
 */
@Component
public class ReglesAccesFinance implements ReglesAcces {

    public static final String LIRE = PermissionFinance.LIRE.code();
    public static final String TRANSFERER = PermissionFinance.TRANSFERER.code();
    public static final String APPROUVER = PermissionFinance.APPROUVER.code();
    public static final String PARAMETRER = PermissionFinance.PARAMETRER.code();
    public static final String LIRE_CONTROLE = PermissionControlePrix.LIRE.code();
    public static final String SAISIR_CONTROLE = PermissionControlePrix.SAISIR.code();
    public static final String EMETTRE_DEMANDE = PermissionControlePrix.EMETTRE.code();
    public static final String REPONDRE_DEMANDE = PermissionControlePrix.REPONDRE.code();
    public static final String LIRE_BUDGET = PermissionBudget.LIRE.code();
    public static final String SAISIR_BUDGET = PermissionBudget.SAISIR.code();
    public static final String APPROUVER_BUDGET = PermissionBudget.APPROUVER.code();
    public static final String SAISIR_PREVISIONNEL = PermissionBudget.PREVISIONNEL.code();
    static final String RACINE = "/api/v1/finance";
    static final String CONTROLE = RACINE + "/controle-prix";
    static final String DEMANDES = RACINE + "/demandes";
    static final String TRANSFERTS = RACINE + "/transferts";
    static final String PARAMETRES = RACINE + "/parametres";
    static final String BUDGETS = RACINE + "/budgets";
    static final String TAUX_CHANGE = RACINE + "/taux-change";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, TRANSFERER, APPROUVER, PARAMETRER, LIRE_CONTROLE, SAISIR_CONTROLE, EMETTRE_DEMANDE, REPONDRE_DEMANDE, LIRE_BUDGET,
                SAISIR_BUDGET, APPROUVER_BUDGET, SAISIR_PREVISIONNEL);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : paramètres financiers du tenant, tolérances de contrôle des prix comprises. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(PARAMETRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/references", RACINE + "/denrees", RACINE + "/mets", TRANSFERTS,
                        TRANSFERTS + "/*").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, PARAMETRES).hasAnyAuthority(LIRE, PARAMETRER)
                .requestMatchers(HttpMethod.GET, RACINE + "/lots-transferables").hasAuthority(TRANSFERER)
                .requestMatchers(HttpMethod.POST, TRANSFERTS, TRANSFERTS + "/*/reception", TRANSFERTS + "/*/annulation").hasAuthority(TRANSFERER)
                .requestMatchers(HttpMethod.POST, TRANSFERTS + "/*/approbation", TRANSFERTS + "/*/refus").hasAuthority(APPROUVER)
                .requestMatchers(HttpMethod.PUT, PARAMETRES, CONTROLE + "/parametres").hasAuthority(PARAMETRER)
                .requestMatchers(HttpMethod.GET, TAUX_CHANGE).hasAuthority(PARAMETRER)
                .requestMatchers(HttpMethod.POST, TAUX_CHANGE).hasAuthority(PARAMETRER)
                .requestMatchers(HttpMethod.GET, CONTROLE, CONTROLE + "/references", CONTROLE + "/parametres", CONTROLE + "/export.csv",
                        DEMANDES, DEMANDES + "/*", DEMANDES + "/*/pieces-jointes", DEMANDES + "/*/pieces-jointes/*")
                .hasAuthority(LIRE_CONTROLE)
                .requestMatchers(HttpMethod.POST, DEMANDES + "/*/pieces-jointes").hasAuthority(SAISIR_CONTROLE)
                .requestMatchers(HttpMethod.GET, CONTROLE + "/commandes/*").hasAuthority(SAISIR_CONTROLE)
                .requestMatchers(HttpMethod.POST, RACINE + "/factures", DEMANDES, DEMANDES + "/*/reglement").hasAuthority(SAISIR_CONTROLE)
                .requestMatchers(HttpMethod.POST, DEMANDES + "/*/reponse").hasAnyAuthority(SAISIR_CONTROLE, REPONDRE_DEMANDE)
                .requestMatchers(HttpMethod.POST, DEMANDES + "/*/emission").hasAuthority(EMETTRE_DEMANDE)
                .requestMatchers(HttpMethod.GET, BUDGETS + "/imputations").hasAuthority(PARAMETRER)
                .requestMatchers(HttpMethod.POST, BUDGETS + "/imputations/*/relance").hasAuthority(PARAMETRER)
                .requestMatchers(HttpMethod.GET, BUDGETS, BUDGETS + "/*").hasAuthority(LIRE_BUDGET)
                .requestMatchers(HttpMethod.PUT, BUDGETS + "/parametres").hasAuthority(PARAMETRER)
                .requestMatchers(HttpMethod.PUT, BUDGETS + "/previsionnel/*/*").hasAuthority(SAISIR_PREVISIONNEL)
                .requestMatchers(HttpMethod.POST, BUDGETS + "/*/approbation").hasAuthority(APPROUVER_BUDGET)
                .requestMatchers(HttpMethod.POST, BUDGETS, BUDGETS + "/comptes-a-payer/*/debours").hasAuthority(SAISIR_BUDGET)
                .requestMatchers(HttpMethod.PUT, BUDGETS + "/*").hasAuthority(SAISIR_BUDGET);
    }
}
