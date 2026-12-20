package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.integration.application.port.CommandesAttendues;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisResumeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAttendueVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeRechercheeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcartVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneCommandeeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.service.ComparaisonAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProduit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneCommandee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroLotAnnonce;

import java.util.List;

/**
 * Rapprochement d'un avis de sa commande (EF-41, ADR 0158) : les lignes commandées sont relues à chaque comparaison par le port publié
 * de l'approvisionnement, puis comparées par le domaine ; les constats sont rendus tels quels, chacun avec ses lignes.
 */
public class RapprochementAvis {

    private final CommandesAttendues commandes;

    public RapprochementAvis(CommandesAttendues commandes) {
        this.commandes = commandes;
    }

    /** Constats de l'avis ; une commande devenue introuvable compte toutes les lignes annoncées comme non commandées. */
    public List<Ecart> comparer(AvisLivraison avis) {
        List<LigneCommandee> commandees = commandes.commande(avis.locataire(), new CommandeRechercheeVue(
                avis.rattachement().fournisseur().valeur(), avis.contenu().numeroCommande())).map(RapprochementAvis::lignes).orElse(List.of());
        return ComparaisonAvis.comparer(commandees, avis.contenu().lignes());
    }

    /** L'avis résumé, sa livraison prévue, sa conformité et ses constats expliqués. */
    public AvisDetailVue detail(AvisLivraison avis) {
        List<Ecart> ecarts = comparer(avis);
        return new AvisDetailVue(resume(avis), avis.contenu().livraisonPrevue(), ComparaisonAvis.estConforme(ecarts),
                ecarts.stream().map(RapprochementAvis::vue).toList());
    }

    static AvisResumeVue resume(AvisLivraison avis) {
        return new AvisResumeVue(avis.id().valeur(), avis.contenu().numero().valeur(), avis.rattachement().fournisseur().valeur(),
                new AvisResumeVue.Commande(avis.rattachement().commande(), avis.contenu().numeroCommande(),
                        avis.rattachement().site()), avis.recuLe(), avis.contenu().lignes().size());
    }

    public static List<LigneCommandee> lignes(CommandeAttendueVue commande) {
        return commande.lignes().stream().map(RapprochementAvis::ligne).toList();
    }

    public static EcartVue vue(Ecart ecart) {
        return new EcartVue(ecart.type().name(), ecart.commandee().map(ligne -> new EcartVue.Commandee(ligne.code().valeur(),
                ligne.denree(), ligne.format(), ligne.quantite())), ecart.annoncee().map(RapprochementAvis::annoncee), ecart.difference());
    }

    private static EcartVue.Annoncee annoncee(LigneAvis ligne) {
        return new EcartVue.Annoncee(ligne.code().valeur(), ligne.quantite(), ligne.tracabilite().lot().map(NumeroLotAnnonce::valeur),
                ligne.tracabilite().peremption());
    }

    private static LigneCommandee ligne(LigneCommandeeVue ligne) {
        return new LigneCommandee(new CodeProduit(ligne.codeProduit()), ligne.denree(), ligne.format(), ligne.quantite());
    }
}
