package ca.vinaitsolution.vinafoodservice.identite.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimGroupeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimListeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimMembreReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimMetaReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimUtilisateurDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimUtilisateurReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Traduction entre les ressources SCIM 2.0 (RFC 7643, 7644) et les vues et critères du provisionnement (ADR 0111). */
public final class ScimMappeur {

    public static final String SCHEMA_UTILISATEUR = "urn:ietf:params:scim:schemas:core:2.0:User";
    public static final String SCHEMA_GROUPE = "urn:ietf:params:scim:schemas:core:2.0:Group";
    public static final String SCHEMA_LISTE = "urn:ietf:params:scim:api:messages:2.0:ListResponse";
    public static final String UTILISATEURS = "/scim/v2/Users";
    public static final String GROUPES = "/scim/v2/Groups";
    static final String FILTRE_INVALIDE = "identite.scim.filtre-invalide";
    static final String CHAMP_FILTRE = "filter";
    private static final Pattern EGALITE = Pattern.compile("\\s*([A-Za-z][A-Za-z0-9.]*)\\s+eq\\s+\"((?:[^\"\\\\]|\\\\.)*)\"\\s*",
            Pattern.CASE_INSENSITIVE);

    private ScimMappeur() {
    }

    public static ScimUtilisateurReponse utilisateur(UtilisateurProvisionneVue vue) {
        String id = vue.id().toString();
        return new ScimUtilisateurReponse(List.of(SCHEMA_UTILISATEUR), id, vue.identifiantExterne(), vue.nomUtilisateur(),
                vue.nomAffiche(), vue.actif(), new ScimMetaReponse("User", UTILISATEURS + "/" + id));
    }

    public static ScimGroupeReponse groupe(GroupeProvisionneVue vue) {
        String id = vue.id().toString();
        return new ScimGroupeReponse(List.of(SCHEMA_GROUPE), id, vue.identifiantExterne().orElse(null), vue.nom(),
                vue.membres().stream().map(membre -> new ScimMembreReponse(membre.toString())).toList(),
                new ScimMetaReponse("Group", GROUPES + "/" + id));
    }

    public static <V, R> ScimListeReponse<R> liste(Page<V> page, Function<V, R> conversion) {
        List<R> ressources = page.elements().stream().map(conversion).toList();
        return new ScimListeReponse<>(List.of(SCHEMA_LISTE), page.total(), page.page(), ressources.size(), ressources);
    }

    /** Nom affiché : {@code displayName}, sinon le nom formaté, sinon le nom d'utilisateur. */
    public static String nomAffiche(ScimUtilisateurDemande demande) {
        return Optional.ofNullable(demande.displayName())
                .or(() -> Optional.ofNullable(demande.name()).map(ScimUtilisateurDemande.Nom::formatted))
                .orElse(demande.userName());
    }

    /**
     * Critères d'une liste : {@code startIndex} inférieur à 1 vaut 1, {@code count} est ramené entre 0 et 100 (RFC 7644 §3.4.2.4).
     * Seul le filtre {@code attribut eq "valeur"} est admis, sur un attribut de la ressource ; tout autre filtre rend 400.
     */
    public static CriteresScim criteres(String filtre, Integer debut, Integer nombre, Set<String> attributs) {
        int premier = Math.min(Math.max(debut == null ? 1 : debut, 1), CriteresScim.DEBUT_MAXIMUM);
        int combien = Math.min(Math.max(nombre == null ? CriteresScim.NOMBRE_MAXIMUM : nombre, 0), CriteresScim.NOMBRE_MAXIMUM);
        return new CriteresScim(egalite(filtre, attributs), premier, combien);
    }

    private static Optional<CriteresScim.Egalite> egalite(String filtre, Set<String> attributs) {
        if (filtre == null || filtre.isBlank()) {
            return Optional.empty();
        }
        Matcher lu = EGALITE.matcher(filtre);
        if (!lu.matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP_FILTRE, FILTRE_INVALIDE);
        }
        String attribut = attributs.stream().filter(connu -> connu.equalsIgnoreCase(lu.group(1))).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp(CHAMP_FILTRE, FILTRE_INVALIDE));
        return Optional.of(new CriteresScim.Egalite(attribut, lu.group(2).replaceAll("\\\\(.)", "$1")));
    }

    /** Identifiant SCIM lu d'un chemin ou d'une valeur : un identifiant mal formé ne désigne aucune ressource (404). */
    public static Optional<UUID> identifiant(String valeur) {
        try {
            return Optional.ofNullable(valeur).map(String::strip).map(UUID::fromString)
                    .filter(lu -> lu.toString().equals(valeur.strip().toLowerCase(Locale.ROOT)));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
