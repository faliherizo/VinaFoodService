package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.PreparerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ControleFactures;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandePrepareeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.FactureIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.LigneDejaDemandee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutLigneControlee;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Prépare une demande de crédit ou de charge (VF-21, EF-43 ; ADR 0147) à partir de lignes d'une facture de la portée de
 * {@code finance.controle.saisir} : chaque ligne est recontrôlée à l'instant, doit être en écart et ne figurer dans aucune demande en
 * cours ; ses facteurs sont figés. Le numéro est tiré dans l'unité de travail qui ajoute la demande.
 */
public class PreparerDemandeGestionnaire {

    private final Depots depots;
    private final Services services;

    /** Factures, demandes, numéros et paramètres du contrôle. */
    public record Depots(FactureRepository factures, DemandeAjustementRepository demandes, NumerosDemandeRepository numeros,
                         ParametresControleRepository parametres) {
    }

    /** Contrôle des factures, portée, unité de travail, horloge et identifiants. */
    public record Services(ControleFactures controle, PorteeControle portee, UniteDeTravailFinance unite, Horloge horloge,
                           GenerateurIdentifiant identifiants) {
    }

    public PreparerDemandeGestionnaire(Depots depots, Services services) {
        this.depots = depots;
        this.services = services;
    }

    public DemandePrepareeVue traiter(PreparerDemandeCommande commande) {
        PerimetreControle perimetre = services.portee().perimetre(PermissionControlePrix.SAISIR);
        FactureFournisseur facture = commande.facture().flatMap(id -> depots.factures().charger(commande.locataire(), new FactureId(id)))
                .filter(trouvee -> perimetre.couvre(trouvee.entete().fournisseur(), trouvee.entete().site()))
                .orElseThrow(FactureIntrouvable::new);
        Justification motif = new Justification(commande.motif().orElse(null));
        List<LigneAjustement> lignes = lignesEnEcart(commande, facture);
        Set<DenreeId> demandees = depots.demandes().denreesDemandees(commande.locataire(), facture.id());
        if (lignes.stream().anyMatch(ligne -> demandees.contains(ligne.denree()))) {
            throw new LigneDejaDemandee();
        }
        Instant maintenant = services.horloge().maintenant();
        int annee = maintenant.atZone(ZoneOffset.UTC).getYear();
        DemandeAjustement.Preparation preparation = new DemandeAjustement.Preparation(new DemandeAjustement.Origine(facture.id(),
                // Les écarts sont calculés sur les prix convertis : la demande est dans la devise de tenue (ADR 0172).
                facture.entete().fournisseur(), facture.entete().site()), facture.taux().cible(), lignes, motif,
                new Acte(commande.auteur(), maintenant));
        return services.unite().executer(() -> {
            DemandeAjustement demande = DemandeAjustement.preparer(new DemandeId(services.identifiants().nouveau()), commande.locataire(),
                    preparation, nature -> NumeroAjustement.de(nature, annee, depots.numeros().prochain(commande.locataire(), nature, annee)));
            depots.demandes().ajouter(demande);
            return new DemandePrepareeVue(demande.id().valeur(), demande.entete().numero().valeur(), demande.entete().nature(),
                    demande.montant());
        });
    }

    private List<LigneAjustement> lignesEnEcart(PreparerDemandeCommande commande, FactureFournisseur facture) {
        Set<DenreeId> choisies = commande.denrees().stream().map(DenreeId::new).collect(Collectors.toSet());
        ParametresControle parametres = depots.parametres().charger(commande.locataire())
                .orElseGet(() -> ParametresControle.parDefaut(commande.locataire()));
        Map<DenreeId, LigneControlee> controlees = services.controle().controler(commande.locataire(), List.of(facture),
                parametres.tolerance()).getFirst().lignes().stream()
                .collect(Collectors.toMap(ligne -> ligne.ligne().denree(), Function.identity()));
        boolean sontToutesEnEcart = !choisies.isEmpty() && choisies.size() == commande.denrees().size()
                && choisies.stream().allMatch(denree -> Optional.ofNullable(controlees.get(denree))
                .filter(ligne -> ligne.statut() == StatutLigneControlee.EN_ECART).isPresent());
        if (!sontToutesEnEcart) {
            throw ValidationEchouee.surLeChamp("denreeIds", DemandeAjustement.LIGNES_INVALIDES);
        }
        return facture.lignes().stream().filter(ligne -> choisies.contains(ligne.denree())).map(ligne -> controlees.get(ligne.denree()))
                .map(ligne -> new LigneAjustement(ligne.ligne().denree(), ligne.ligne().designation(), ligne.ecart(),
                        ligne.facteurs().orElseThrow())).toList();
    }
}
