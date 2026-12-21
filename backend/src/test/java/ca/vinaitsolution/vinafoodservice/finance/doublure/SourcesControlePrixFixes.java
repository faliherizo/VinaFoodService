package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.FournisseursFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Sources fixes du contrôle des prix (commandes reçues, prix de référence, fournisseurs, sites), réglées par chaque essai. */
public final class SourcesControlePrixFixes implements CommandesFacturation, PrixFacturation, FournisseursFacturation, SitesFinance {

    private final Map<String, CommandeFactureeVue> commandes = new LinkedHashMap<>();
    private final Map<UUID, PrixReference> prix = new HashMap<>();
    private final Map<FournisseurId, String> fournisseurs = new HashMap<>();
    private final Map<UUID, SiteFinanceVue> sites = new LinkedHashMap<>();
    private final List<Achat> achats = new ArrayList<>();

    /** Commande envoyée de poulet (3 caisses à 88 $), reçue et attestée le jour donné avec la quantité gardée donnée. */
    public CommandeFactureeVue commande(String numero, ControlePrixFabrique.Destination destination, Optional<LocalDate> attesteeLe,
                                        String gardee) {
        CommandeFactureeVue commande = new CommandeFactureeVue(UUID.randomUUID(), numero, destination.site().valeur(),
                destination.fournisseur().valeur(), attesteeLe.map(jour -> new CommandeFactureeVue.Livraison(jour, true)),
                List.of(new CommandeFactureeVue.Article(UUID.randomUUID(), ControlePrixFabrique.POULET,
                        new CommandeFactureeVue.Produit(UUID.randomUUID(), "DN-44120", "Caisse de 4 × 4,5 kg"), new BigDecimal("3"),
                        new BigDecimal("88"), attesteeLe.map(jour -> new BigDecimal(gardee)))));
        commandes.put(numero, commande);
        return commande;
    }

    public void ajouter(CommandeFactureeVue commande) {
        commandes.put(commande.numero(), commande);
    }

    /** Prix de référence de l'article de chaque ligne de la commande. */
    public void convenir(CommandeFactureeVue commande, String montant, SourcePrixConvenu source, Optional<BigDecimal> tolerance) {
        commande.articles().forEach(article -> prix.put(article.produit().articleId(), new PrixReference(new BigDecimal(montant), source,
                tolerance)));
    }

    /** Prix convenu au contrat nommé, avec sa tolérance, pour l'article de chaque ligne de la commande (VF-60). */
    public void convenirAuContrat(CommandeFactureeVue commande, String montant, BigDecimal tolerance, String contrat) {
        commande.articles().forEach(article -> prix.put(article.produit().articleId(), new PrixReference(new BigDecimal(montant),
                SourcePrixConvenu.CONTRAT, Optional.of(tolerance), Optional.of(contrat))));
    }

    public void nommer(FournisseurId fournisseur, String nom) {
        fournisseurs.put(fournisseur, nom);
    }

    public SiteFinanceVue site(SiteId site, String nom) {
        SiteFinanceVue vue = new SiteFinanceVue(site.valeur(), "S-" + sites.size(), nom, true);
        sites.put(site.valeur(), vue);
        return vue;
    }

    public List<Achat> achats() {
        return List.copyOf(achats);
    }

    @Override
    public Optional<CommandeFactureeVue> commande(LocataireId locataire, String numero) {
        return Optional.ofNullable(commandes.get(numero));
    }

    @Override
    public List<CommandeFactureeVue> commandes(LocataireId locataire, Set<UUID> ids) {
        return commandes.values().stream().filter(commande -> ids.contains(commande.id())).toList();
    }

    @Override
    public Map<UUID, PrixReference> prix(LocataireId locataire, Achat achat, Set<UUID> articles) {
        achats.add(achat);
        return prix.entrySet().stream().filter(entree -> articles.contains(entree.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public Optional<String> nom(LocataireId locataire, FournisseurId fournisseur) {
        return Optional.ofNullable(fournisseurs.get(fournisseur));
    }

    @Override
    public Optional<SiteFinanceVue> site(LocataireId locataire, SiteId site) {
        return Optional.ofNullable(sites.get(site.valeur()));
    }

    @Override
    public List<SiteFinanceVue> sites(LocataireId locataire) {
        return List.copyOf(sites.values());
    }
}
