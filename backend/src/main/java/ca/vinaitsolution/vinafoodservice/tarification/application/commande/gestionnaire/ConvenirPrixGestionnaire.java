package ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.ConvenirPrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ArticlesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.IdentifiantVersionVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ContratIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Tolerance;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Ajoute un prix convenu au contrat, sur sa version lue (VF-03, CA-10 ; EF-43) : un article actif du fournisseur du contrat,
 * désigné par son code produit, un prix et une tolérance ; toutes les erreurs par champ. Consigné au journal de configuration.
 */
public class ConvenirPrixGestionnaire {

    static final String ARTICLE_INCONNU = "tarification.prix-convenu.article-inconnu";

    private final ContratRepository contrats;
    private final ArticlesTarification articles;
    private final PorteeTarification portee;
    private final Horloge horloge;

    public ConvenirPrixGestionnaire(ContratRepository contrats, ArticlesTarification articles, PorteeTarification portee,
                                    Horloge horloge) {
        this.contrats = contrats;
        this.articles = articles;
        this.portee = portee;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "tarification.contrat.convenir-prix", objet = "contrat")
    public IdentifiantVersionVue traiter(ConvenirPrixCommande commande) {
        portee.exiger(PermissionTarification.ECRIRE);
        Contrat courant = contrats.charger(commande.locataire(), commande.contrat()).orElseThrow(ContratIntrouvable::new);
        Contrat.PrixConvenu prix = prixConvenu(courant, commande);
        Contrat modifie = courant.convenir(prix, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        contrats.mettreAJour(modifie, commande.versionLue());
        return new IdentifiantVersionVue(prix.article().article().valeur(), modifie.revision().version().numero());
    }

    private Contrat.PrixConvenu prixConvenu(Contrat contrat, ConvenirPrixCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        String code = Objects.requireNonNullElse(commande.saisie().codeProduit(), "").strip();
        Optional<ArticleRetenu> article = Optional.ofNullable(articles.actifsParCode(commande.locataire(),
                contrat.entete().fournisseur(), Set.of(code)).get(code));
        if (article.isEmpty()) {
            erreurs.ajouter("codeProduit", ARTICLE_INCONNU);
        }
        Optional<Montant> montant = erreurs.champ(() -> new Montant(commande.saisie().prix()));
        Optional<Tolerance> tolerance = erreurs.champ(() -> new Tolerance(commande.saisie().tolerance()));
        erreurs.verifier();
        return new Contrat.PrixConvenu(article.orElseThrow(), montant.orElseThrow(), tolerance.orElseThrow());
    }
}
