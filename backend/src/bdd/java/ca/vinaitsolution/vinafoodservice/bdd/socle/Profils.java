package ca.vinaitsolution.vinafoodservice.bdd.socle;

import ca.vinaitsolution.vinafoodservice.support.Jetons;
import io.cucumber.spring.ScenarioScope;

import java.util.ArrayList;
import java.util.List;

/**
 * Jetons des profils du jeu {@code profils.json} dans le tenant du scénario : chaque profil reçoit un rôle portant exactement ses
 * permissions (MT-07). « Sans jeton » : aucun en-tête ; « sans rôle » : utilisateur authentifié, sans permission ; « opératrice de
 * la plateforme » : console de l'éditeur (portée plateforme, ADR 0011).
 */
@ScenarioScope
public class Profils {

    public static final String SANS_JETON = "sans jeton";
    public static final String SANS_ROLE = "sans rôle";
    public static final String OPERATRICE = "opératrice de la plateforme";
    private static final JeuDeDonnees PROFILS = JeuDeDonnees.charger("profils");
    private final Monde monde;

    public Profils(Monde monde) {
        this.monde = monde;
    }

    public String jeton(String profil) {
        return switch (profil) {
            case SANS_JETON -> "";
            case SANS_ROLE -> Jetons.porteurSujet(monde.locataire(), "sans-role");
            case OPERATRICE -> jetonOperatrice();
            default -> Jetons.porteur(monde.locataire(), permissions(profil));
        };
    }

    /** Jeton d'un profil dont les permissions ne valent que pour une installation (portée d'installation, MT-07 CA-2). */
    public String jetonLimite(String profil, String installation) {
        return Jetons.porteurLimite(monde.locataire(), java.util.UUID.fromString(installation), permissions(profil));
    }

    /** Jeton du même profil dans un autre tenant, inscrit (même sujet : un utilisateur affecté à deux tenants, EFT-006). */
    public String jetonAilleurs(String profil, java.util.UUID autreTenant) {
        return Jetons.porteur(autreTenant, permissions(profil));
    }

    /** Jeton d'un tenant jamais inscrit au registre (EFT-002). */
    public String jetonNonInscrit(String profil) {
        return Jetons.porteurNonInscrit(java.util.UUID.randomUUID(), permissions(profil));
    }

    /** Jeton de l'opératrice de la plateforme (console séparée, ADR 0011). */
    public String jetonOperatrice() {
        return Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer");
    }

    /** Jeton d'un utilisateur nommé du tenant : ses droits sont exactement ceux des rôles que la pilote lui attribue. */
    public String jetonDe(String sujet) {
        return Jetons.porteurSujet(monde.locataire(), sujet);
    }

    /** Sujet du jeton d'un profil (l'utilisateur inscrit à sa première requête). */
    public String sujet(String profil) {
        return Jetons.sujet(permissions(profil));
    }

    private static String[] permissions(String profil) {
        List<String> permissions = new ArrayList<>();
        PROFILS.noeud("/" + profil.replace("~", "~0").replace("/", "~1")).forEach(permission -> permissions.add(permission.asString()));
        return permissions.toArray(String[]::new);
    }
}
