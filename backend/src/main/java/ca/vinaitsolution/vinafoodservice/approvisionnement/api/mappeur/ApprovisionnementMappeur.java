package ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.BesoinReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.BesoinsReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.CommandeDetailReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.CommandeReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ContributionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.LacunesReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.LigneCommandeReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BesoinsVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LigneCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RapportBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

import java.util.Map;
import java.util.Optional;

/** Vues de l'approvisionnement → réponses de l'API. */
public final class ApprovisionnementMappeur {

    private ApprovisionnementMappeur() {
    }

    public static BesoinsReponse besoins(BesoinsVue vue) {
        RapportBesoins rapport = vue.rapport();
        RapportBesoins.Lacunes lacunes = rapport.lacunes();
        return new BesoinsReponse(rapport.periode().du(), rapport.periode().au(), vue.prevision().strategie(), vue.prevision().estDesigne(),
                rapport.repartition(), vue.stockTenu(), rapport.besoins().stream().map(besoin -> besoin(besoin, vue.recettes())).toList(),
                new LacunesReponse(lacunes.joursSansMenu(),
                        lacunes.repasSansPrevision().stream().map(repas -> new LacunesReponse.RepasLacuneReponse(repas.jour(),
                                repas.type().valeur())).toList(),
                        lacunes.recettesIntrouvables().stream().map(RecetteId::valeur).sorted().toList(),
                        lacunes.ingredientsInconvertibles().stream().map(ingredient -> new LacunesReponse.IngredientLacuneReponse(
                                ingredient.recette().valeur(), ingredient.denree().valeur())).toList()));
    }

    private static BesoinReponse besoin(Besoin besoin, Map<RecetteId, String> recettes) {
        Besoin.Quantites quantites = besoin.quantites();
        return new BesoinReponse(besoin.denree().valeur(), besoin.nom(), besoin.unite().valeur(), quantites.menus(), quantites.stock(),
                quantites.enAttente(), besoin.net(), besoin.estPartiel(), besoin.contributions().stream()
                .map(part -> new ContributionReponse(part.recette().valeur(), recettes.getOrDefault(part.recette(), ""), part.portions(),
                        part.quantite())).toList());
    }

    public static PageReponse<CommandeReponse> commandes(Page<CommandeVue> page) {
        return new PageReponse<>(page.elements().stream().map(ApprovisionnementMappeur::commande).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    public static CommandeReponse commande(CommandeVue vue) {
        CommandeVue.Destination destination = vue.destination();
        return new CommandeReponse(vue.id(), vue.numero(), destination.siteId(), destination.site().orElse(""), destination.fournisseurId(),
                destination.fournisseur().orElse(""), vue.livraisonLe(), vue.bilan().etat(), vue.bilan().montant(), vue.bilan().lignes(),
                vue.bilan().statut());
    }

    public static CommandeDetailReponse detail(CommandeDetailVue vue) {
        CommandeDetailVue.Suivi suivi = vue.suivi();
        CommandeDetailVue.Decision decision = suivi.decision();
        return new CommandeDetailReponse(commande(vue.commande()), vue.periode().du(), vue.periode().au(), suivi.version(),
                acte(Optional.of(suivi.preparation())), acte(suivi.soumission()), acte(decision.acte()), decision.commentaire().orElse(null),
                decision.envoyeeLe().orElse(null), vue.lignes().stream().map(ApprovisionnementMappeur::ligne).toList(), vue.cycle().avenant(),
                confirmation(vue.cycle()), annulation(vue.cycle()), vue.cycle().echecs().stream()
                .map(echec -> new CommandeDetailReponse.EchecEnvoiReponse(echec.canal(), echec.le())).toList(),
                vue.cycle().avenants().stream().map(ApprovisionnementMappeur::avenant).toList());
    }

    private static CommandeDetailReponse.ConfirmationReponse confirmation(CommandeDetailVue.Cycle cycle) {
        return cycle.confirmation().map(faite -> new CommandeDetailReponse.ConfirmationReponse(faite.origine(), faite.acte().par(),
                faite.acte().le())).orElse(null);
    }

    private static CommandeDetailReponse.AnnulationReponse annulation(CommandeDetailVue.Cycle cycle) {
        return cycle.annulation().map(faite -> new CommandeDetailReponse.AnnulationReponse(faite.motif(), faite.acte().par(),
                faite.acte().le())).orElse(null);
    }

    private static CommandeDetailReponse.AvenantReponse avenant(CommandeDetailVue.AvenantVue avenant) {
        return new CommandeDetailReponse.AvenantReponse(avenant.numero(), avenant.motif(), avenant.acte().par(), avenant.acte().le(),
                avenant.lignes().stream().map(ligne -> new CommandeDetailReponse.ChangementReponse(ligne.denreeId(), ligne.denree(),
                        ligne.avant(), ligne.apres())).toList());
    }

    private static CommandeDetailReponse.ActeReponse acte(Optional<CommandeDetailVue.Acte> acte) {
        return acte.map(fait -> new CommandeDetailReponse.ActeReponse(fait.par(), fait.le())).orElse(null);
    }

    private static LigneCommandeReponse ligne(LigneCommandeVue ligne) {
        LigneCommandeVue.Besoin besoin = ligne.besoin();
        LigneCommandeVue.Commandee commandee = ligne.commandee();
        return new LigneCommandeReponse(ligne.denree().id(), ligne.denree().nom(), ligne.denree().uniteId(), ligne.article().id(),
                ligne.article().codeProduit(), ligne.article().format(), ligne.article().facteur(), besoin.menus(), besoin.stock(),
                besoin.enAttente(), besoin.net(), commandee.proposee(), commandee.quantite(), commandee.prix(), commandee.montant());
    }
}
