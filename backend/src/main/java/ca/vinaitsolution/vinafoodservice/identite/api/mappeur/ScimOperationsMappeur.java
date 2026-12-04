package ca.vinaitsolution.vinafoodservice.identite.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimModificationDemande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande.Nature;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande.Operation;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierUtilisateurProvisionneCommande.Changements;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.TropDeMembresGroupe;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Opérations SCIM {@code PATCH} (RFC 7644 §3.5.2) traduites en changements d'un compte ou en opérations sur un groupe. Les noms
 * d'opérations et d'attributs sont lus sans égard à la casse, et les booléens écrits en texte ({@code "False"}) admis : Entra les
 * envoie ainsi. Un attribut que la plateforme ne conserve pas est ignoré ; une opération inconnue rend 400. Le nombre d'opérations et
 * le total des membres qu'elles désignent sont bornés ici, avant toute lecture de la base.
 */
public final class ScimOperationsMappeur {

    static final String OPERATION_INVALIDE = "identite.scim.operation-invalide";
    static final String VALEUR_INVALIDE = "identite.scim.valeur-invalide";
    static final String TROP_D_OPERATIONS = "identite.scim.trop-d-operations";
    /** Entra envoie une opération par attribut et regroupe les membres : 100 suffit largement et borne le travail d'une requête. */
    public static final int OPERATIONS_MAXIMUM = 100;
    private static final String MEMBRES = "members";
    private static final Pattern MEMBRE_FILTRE = Pattern.compile("members\\s*\\[\\s*value\\s+eq\\s+\"([^\"]+)\"\\s*]",
            Pattern.CASE_INSENSITIVE);

    private ScimOperationsMappeur() {
    }

    /** Changements d'un compte ; seules {@code add} et {@code replace} changent un attribut, {@code remove} est sans effet. */
    public static Changements changements(ScimModificationDemande demande) {
        Changements cumul = new Changements(null, null, null);
        for (ScimModificationDemande.Operation operation : operations(demande)) {
            String op = op(operation);
            if (!op.equals("remove")) {
                cumul = cumuler(cumul, operation);
            }
        }
        return cumul;
    }

    private static Changements cumuler(Changements cumul, ScimModificationDemande.Operation operation) {
        if (operation.path() == null) {
            JsonNode valeurs = objet(operation.value());
            Changements suite = cumul;
            for (String attribut : valeurs.propertyNames()) {
                suite = attribuer(suite, attribut, valeurs.get(attribut));
            }
            return suite;
        }
        return attribuer(cumul, operation.path(), operation.value());
    }

    private static Changements attribuer(Changements cumul, String attribut, JsonNode valeur) {
        return switch (attribut.strip().toLowerCase(Locale.ROOT)) {
            case "username" -> new Changements(texte(valeur), cumul.nomAffiche(), cumul.actif());
            case "displayname" -> new Changements(cumul.nomUtilisateur(), texte(valeur), cumul.actif());
            case "active" -> new Changements(cumul.nomUtilisateur(), cumul.nomAffiche(), booleen(valeur));
            default -> cumul;
        };
    }

    /** Opérations sur un groupe, dans l'ordre reçu. */
    public static List<Operation> operationsGroupe(ScimModificationDemande demande) {
        List<Operation> traduites = new ArrayList<>();
        for (ScimModificationDemande.Operation operation : operations(demande)) {
            traduites.addAll(groupe(op(operation), operation));
        }
        if (traduites.stream().mapToInt(operation -> operation.membres().size()).sum() > GroupeProvisionne.MEMBRES_MAXIMUM) {
            throw new TropDeMembresGroupe();
        }
        return traduites;
    }

    private static List<Operation> groupe(String op, ScimModificationDemande.Operation operation) {
        if (operation.path() == null) {
            return sansChemin(op, objet(operation.value()));
        }
        Matcher filtre = MEMBRE_FILTRE.matcher(operation.path().strip());
        if (filtre.matches() && op.equals("remove")) {
            return List.of(new Operation(Nature.RETIRER_MEMBRES, identifiants(List.of(filtre.group(1))), null));
        }
        return attributGroupe(op, operation.path().strip().toLowerCase(Locale.ROOT), operation.value());
    }

    private static List<Operation> sansChemin(String op, JsonNode valeurs) {
        List<Operation> traduites = new ArrayList<>();
        for (String attribut : valeurs.propertyNames()) {
            traduites.addAll(attributGroupe(op, attribut.toLowerCase(Locale.ROOT), valeurs.get(attribut)));
        }
        return traduites;
    }

    private static List<Operation> attributGroupe(String op, String attribut, JsonNode valeur) {
        return switch (attribut) {
            case "members" -> List.of(operationMembres(op, valeur));
            case "displayname" -> List.of(new Operation(Nature.RENOMMER, List.of(), texte(valeur)));
            case "externalid" -> List.of(new Operation(Nature.CHANGER_IDENTIFIANT_EXTERNE, List.of(),
                    op.equals("remove") ? null : texte(valeur)));
            default -> List.of();
        };
    }

    /** {@code remove} sans valeur retire tous les membres (RFC 7644 §3.5.2.2). */
    private static Operation operationMembres(String op, JsonNode valeur) {
        if (op.equals("remove") && (valeur == null || valeur.isNull())) {
            return new Operation(Nature.REMPLACER_MEMBRES, List.of(), null);
        }
        return new Operation(natureMembres(op), membres(valeur), null);
    }

    private static Nature natureMembres(String op) {
        return switch (op) {
            case "add" -> Nature.AJOUTER_MEMBRES;
            case "remove" -> Nature.RETIRER_MEMBRES;
            default -> Nature.REMPLACER_MEMBRES;
        };
    }

    private static List<ScimModificationDemande.Operation> operations(ScimModificationDemande demande) {
        List<ScimModificationDemande.Operation> operations = Optional.ofNullable(demande.operations()).orElse(List.of());
        if (operations.size() > OPERATIONS_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("Operations", TROP_D_OPERATIONS);
        }
        return operations;
    }

    private static String op(ScimModificationDemande.Operation operation) {
        String op = Optional.ofNullable(operation.op()).map(valeur -> valeur.strip().toLowerCase(Locale.ROOT)).orElse("");
        if (!List.of("add", "remove", "replace").contains(op)) {
            throw ValidationEchouee.surLeChamp("op", OPERATION_INVALIDE);
        }
        return op;
    }

    private static JsonNode objet(JsonNode valeur) {
        if (valeur == null || !valeur.isObject()) {
            throw ValidationEchouee.surLeChamp("value", VALEUR_INVALIDE);
        }
        return valeur;
    }

    private static String texte(JsonNode valeur) {
        if (valeur == null || !valeur.isString()) {
            throw ValidationEchouee.surLeChamp("value", VALEUR_INVALIDE);
        }
        return valeur.asString();
    }

    private static Boolean booleen(JsonNode valeur) {
        if (valeur != null && valeur.isBoolean()) {
            return valeur.asBoolean();
        }
        String lu = valeur != null && valeur.isString() ? valeur.asString().strip().toLowerCase(Locale.ROOT) : "";
        if (!lu.equals("true") && !lu.equals("false")) {
            throw ValidationEchouee.surLeChamp("active", VALEUR_INVALIDE);
        }
        return Boolean.valueOf(lu);
    }

    /** Membres d'une opération : un tableau de {@code {value}} ; absent, aucun. */
    private static List<UUID> membres(JsonNode valeur) {
        if (valeur == null || valeur.isNull()) {
            return List.of();
        }
        if (!valeur.isArray()) {
            throw ValidationEchouee.surLeChamp(MEMBRES, VALEUR_INVALIDE);
        }
        List<String> lus = new ArrayList<>();
        valeur.forEach(membre -> lus.add(membre.path("value").isString() ? membre.path("value").asString() : ""));
        return identifiants(lus);
    }

    private static List<UUID> identifiants(List<String> valeurs) {
        return valeurs.stream().map(valeur -> ScimMappeur.identifiant(valeur)
                .orElseThrow(() -> ValidationEchouee.surLeChamp(MEMBRES, VALEUR_INVALIDE))).toList();
    }
}
