package ca.vinaitsolution.vinafoodservice.audit.infrastructure.interception.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.JournaliserModificationCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.JournaliserModificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.DomaineConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.POJONode;

import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Journal de configuration par interception (MT-05, ADR 0013) : la commande annotée et l'écriture de son entrée s'exécutent dans
 * une même transaction ; une exception de l'une ou de l'autre annule tout. Le contenu journalisé est la commande aplatie, sans
 * tenant ni acteur, ni la version lue d'une édition concurrente (ADR 0040) : donnée technique du verrou optimiste, elle n'est pas
 * une configuration et ferait apparaître un écart à chaque version.
 */
@Aspect
@Component
public class InterceptionConfigurationAdaptateur {

    static final String PARAMETRES_DU_TENANT = "tenant";
    private static final List<String> ACTEURS = List.of("auteur", "acteur", "approbateur");
    private static final Set<String> RETIRES = Set.of("locataire", "auteur", "acteur", "approbateur", "versionLue");

    private final TransactionTemplate transaction;
    private final ObjectProvider<JournaliserModificationGestionnaire> journal;
    private final ContexteUtilisateur utilisateur;
    private final JsonMapper json;

    public InterceptionConfigurationAdaptateur(TransactionTemplate transaction, ObjectProvider<JournaliserModificationGestionnaire> journal,
                                               ContexteUtilisateur utilisateur, JsonMapper json) {
        this.transaction = transaction;
        this.journal = journal;
        this.utilisateur = utilisateur;
        this.json = json;
    }

    @Around("@annotation(journalisee)")
    public Object journaliser(ProceedingJoinPoint point, ModificationConfiguration journalisee) {
        return transaction.execute(etat -> {
            Object resultat = poursuivre(point);
            JsonNode commande = json.valueToTree(point.getArgs()[0]);
            LocataireId locataire = new LocataireId(UUID.fromString(commande.path("locataire").path("valeur").asString()));
            journal.getObject().traiter(new JournaliserModificationCommande(locataire, new Modification(acteur(commande),
                    new DomaineConfiguration(journalisee.domaine()), objet(journalisee, commande, resultat), contenu(commande))));
            return resultat;
        });
    }

    /** Une exception vérifiée inattendue (aucune commande n'en déclare) devient une erreur non vérifiée qui annule tout. */
    static Object poursuivre(ProceedingJoinPoint point) {
        try {
            return point.proceed();
        } catch (RuntimeException | Error refus) {
            throw refus;
        } catch (Throwable inattendue) {
            throw new IllegalStateException(inattendue);
        }
    }

    /** Acteur porté par la commande (auteur, acteur ou approbateur), sinon la personne authentifiée de la requête. */
    private String acteur(JsonNode commande) {
        return ACTEURS.stream().map(champ -> commande.path(champ).path("sujet")).filter(noeud -> !noeud.isMissingNode())
                .map(JsonNode::asString).findFirst().orElseGet(() -> utilisateur.acteur().sujet());
    }

    private String objet(ModificationConfiguration journalisee, JsonNode commande, Object resultat) {
        if (!journalisee.objet().isEmpty()) {
            return identifiant(commande.path(journalisee.objet()));
        }
        JsonNode rendu = json.valueToTree(resultat);
        return rendu.has("valeur") ? rendu.get("valeur").asString() : PARAMETRES_DU_TENANT;
    }

    private static String identifiant(JsonNode noeud) {
        return noeud.has("valeur") ? noeud.get("valeur").asString() : noeud.asString();
    }

    static SortedMap<String, String> contenu(JsonNode commande) {
        SortedMap<String, String> contenu = new TreeMap<>();
        commande.properties().stream().filter(champ -> !RETIRES.contains(champ.getKey()))
                .forEach(champ -> aplatir(champ.getKey(), champ.getValue(), contenu));
        return contenu;
    }

    /**
     * Objet : « chemin.clé » ; liste : « chemin[i] », valeurs simples triées (un ensemble n'a pas d'ordre) ; null omis. Un binaire
     * (une photographie, par exemple) n'entre jamais au journal : seule sa taille y est écrite, « n octets ».
     */
    private static void aplatir(String chemin, JsonNode noeud, SortedMap<String, String> contenu) {
        if (noeud.isBinary()) {
            contenu.put(chemin, noeud.binaryValue().length + " octets");
        } else if (noeud instanceof POJONode pojo && pojo.getPojo() instanceof byte[] octets) {
            contenu.put(chemin, octets.length + " octets");
        } else if (noeud.isObject()) {
            noeud.properties().forEach(champ -> aplatir(chemin + "." + champ.getKey(), champ.getValue(), contenu));
        } else if (noeud.isArray()) {
            List<JsonNode> elements = IntStream.range(0, noeud.size()).mapToObj(noeud::get).toList();
            List<JsonNode> ordonnes = elements.stream().allMatch(JsonNode::isValueNode)
                    ? elements.stream().sorted((a, b) -> a.asString().compareTo(b.asString())).toList() : elements;
            IntStream.range(0, ordonnes.size()).forEach(rang -> aplatir(chemin + "[" + rang + "]", ordonnes.get(rang), contenu));
        } else if (!noeud.isNull()) {
            contenu.put(chemin, noeud.asString());
        }
    }
}
