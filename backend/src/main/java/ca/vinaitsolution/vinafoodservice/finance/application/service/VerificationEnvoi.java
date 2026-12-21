package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.EnvoyerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ObjetsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ReferencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferenceFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LotTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ObjetTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TypeChargeInterneId;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Vérifie un envoi, champ par champ : le site émetteur est dans la portée de {@code finance.transferer} (sinon 404, ADR 0101) et
 * ouvert ; le bénéficiaire est un autre site ouvert du tenant ; le type de charge est une valeur en vigueur du catalogue désigné ;
 * chaque ligne nomme une denrée ou un mets connu et actif, une seule fois, avec une quantité valide et, pour une denrée, ses lots
 * désignés (VF-58).
 */
public class VerificationEnvoi {

    public static final String SITE_INVALIDE = "finance.transfert.site-invalide";
    public static final String TYPE_CHARGE_INVALIDE = "finance.transfert.type-charge-invalide";
    public static final String OBJET_INVALIDE = "finance.transfert.objet-invalide";
    public static final String QUANTITE_INVALIDE = "finance.transfert.quantite-invalide";

    private final Sources sources;
    private final PorteeUtilisateur portee;

    /** Sites, objets transférables et référentiels du tenant. */
    public record Sources(SitesFinance sites, ObjetsFinance objets, ReferencesFinance references) {
    }

    public VerificationEnvoi(Sources sources, PorteeUtilisateur portee) {
        this.sources = sources;
        this.portee = portee;
    }

    /**
     * @throws SiteIntrouvable si le site émetteur est inconnu ou hors de la portée de l'utilisateur
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee toutes les erreurs, par champ
     */
    public EnvoiVerifie verifier(EnvoyerTransfertCommande commande) {
        LocataireId locataire = commande.locataire();
        EnvoyerTransfertCommande.Entete entete = commande.entete();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteId> emetteur = site(locataire, entete.siteEmetteur(), "siteEmetteurId", erreurs);
        Optional<SiteId> beneficiaire = site(locataire, entete.siteBeneficiaire(), "siteBeneficiaireId", erreurs);
        Optional<Itineraire> itineraire = emetteur.flatMap(depart -> beneficiaire.flatMap(arrivee ->
                erreurs.champ(() -> new Itineraire(depart, arrivee))));
        Optional<NatureTransfert> nature = erreurs.champ(() -> NatureTransfert.depuis(entete.nature()));
        Optional<TypeChargeInterneId> type = typeCharge(locataire, entete.typeCharge(), erreurs);
        List<EnvoiVerifie.LigneVerifiee> lignes = nature.map(choisie -> lignes(commande, choisie, erreurs)).orElseGet(List::of);
        erreurs.verifier();
        return new EnvoiVerifie(nature.orElseThrow(), itineraire.orElseThrow(), type.orElseThrow(), lignes);
    }

    private Optional<SiteId> site(LocataireId locataire, Optional<UUID> saisi, String champ, ErreursValidation erreurs) {
        Optional<SiteFinanceVue> site = saisi.flatMap(id -> sources.sites().site(locataire, new SiteId(id)));
        if (champ.equals("siteEmetteurId") && saisi.isPresent()
                && (site.isEmpty() || !portee.autorise(PermissionFinance.TRANSFERER.code(), saisi.get().toString()))) {
            throw new SiteIntrouvable();
        }
        if (site.filter(SiteFinanceVue::estActif).isEmpty()) {
            erreurs.ajouter(champ, SITE_INVALIDE);
            return Optional.empty();
        }
        return Optional.of(new SiteId(site.get().id()));
    }

    private Optional<TypeChargeInterneId> typeCharge(LocataireId locataire, Optional<UUID> saisi, ErreursValidation erreurs) {
        List<ReferenceFinanceVue> types = sources.references().valeurs(locataire, ReferencesFinance.ROLE_TYPES_CHARGE).orElseGet(List::of);
        Optional<TypeChargeInterneId> type = saisi.filter(id -> types.stream().anyMatch(valeur -> valeur.id().equals(id)
                && valeur.estEnVigueur())).map(TypeChargeInterneId::new);
        if (type.isEmpty()) {
            erreurs.ajouter("typeChargeId", TYPE_CHARGE_INVALIDE);
        }
        return type;
    }

    private List<EnvoiVerifie.LigneVerifiee> lignes(EnvoyerTransfertCommande commande, NatureTransfert nature, ErreursValidation erreurs) {
        List<EnvoyerTransfertCommande.Ligne> saisies = commande.lignes();
        if (saisies.isEmpty() || saisies.size() > TransfertIntersite.LIGNES_MAX) {
            erreurs.ajouter("lignes", TransfertIntersite.LIGNES_INVALIDES);
            return List.of();
        }
        Map<UUID, ObjetFinanceVue> connus = connus(commande, nature);
        Set<UUID> vus = new HashSet<>();
        List<EnvoiVerifie.LigneVerifiee> lignes = new ArrayList<>();
        for (int rang = 0; rang < saisies.size(); rang++) {
            EnvoyerTransfertCommande.Ligne saisie = saisies.get(rang);
            Optional<ObjetFinanceVue> objet = saisie.objet().filter(vus::add).map(connus::get).filter(ObjetFinanceVue::estActif);
            Optional<Quantite> quantite = saisie.quantite().filter(valeur -> Quantite.estValide(valeur, false)).map(Quantite::new);
            signaler(rang, objet.isEmpty(), quantite.isEmpty(), erreurs);
            List<LotTransfere> lots = VerificationLotsDesignes.verifier(new VerificationLotsDesignes.Ligne("lignes[" + rang + "]",
                    saisie.lots(), quantite, nature.toucheLInventaire()), erreurs);
            objet.ifPresent(trouve -> quantite.ifPresent(valeur -> lignes.add(new EnvoiVerifie.LigneVerifiee(
                    new ObjetTransfere(trouve.id(), trouve.nom(), trouve.uniteId()), valeur, lots))));
        }
        return lignes;
    }

    private static void signaler(int rang, boolean objetInvalide, boolean quantiteInvalide, ErreursValidation erreurs) {
        if (objetInvalide) {
            erreurs.ajouter("lignes[" + rang + "].objetId", OBJET_INVALIDE);
        }
        if (quantiteInvalide) {
            erreurs.ajouter("lignes[" + rang + "].quantite", QUANTITE_INVALIDE);
        }
    }

    private Map<UUID, ObjetFinanceVue> connus(EnvoyerTransfertCommande commande, NatureTransfert nature) {
        Set<UUID> identifiants = commande.lignes().stream().flatMap(ligne -> ligne.objet().stream()).collect(Collectors.toSet());
        if (identifiants.isEmpty()) {
            return Map.of();
        }
        return nature.toucheLInventaire() ? sources.objets().denrees(commande.locataire(), identifiants)
                : sources.objets().mets(commande.locataire(), identifiants);
    }
}
