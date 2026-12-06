package ca.vinaitsolution.vinafoodservice.pilotage.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/**
 * Paramètres des alertes saisis (EF-47), contrôlés aux frontières : chaque réglage et chaque niveau, l'erreur nommant son rang
 * ({@code reglages[1].seuil}, {@code niveaux[0].denreeId}) ; denrées du catalogue et sites du tenant seulement.
 */
public final class ParametresAlertesValidation {

    public static final String ACTIF_REQUIS = "pilotage.alertes.actif-requis";
    public static final String DENREE_REQUISE = "pilotage.alertes.denree-requise";
    public static final String DENREE_INCONNUE = "pilotage.alertes.denree-inconnue";
    public static final String SITE_INCONNU = "pilotage.alertes.site-inconnu";

    /** Denrée provisoire d'un niveau saisi sans denrée, déjà refusé sur {@code denreeId} : seule sa quantité est encore contrôlée. */
    private static final UUID AUCUNE_DENREE = new UUID(0, 0);

    private ParametresAlertesValidation() {
    }

    /** Denrées et sites connus du tenant, auxquels les niveaux saisis sont confrontés. */
    public record Connus(Set<UUID> denrees, Set<UUID> sites) {

        public Connus {
            denrees = Set.copyOf(denrees);
            sites = Set.copyOf(sites);
        }
    }

    public static List<ReglageAlerte> reglages(List<RemplacerParametresAlertesCommande.ReglageSaisi> saisis, ErreursValidation erreurs) {
        return IntStream.range(0, saisis.size()).mapToObj(rang -> erreurs.champ(() -> prefixer("reglages[" + rang + "].",
                () -> reglage(saisis.get(rang))))).flatMap(Optional::stream).toList();
    }

    public static List<NiveauCritique> niveaux(List<RemplacerParametresAlertesCommande.NiveauSaisi> saisis, Connus connus,
                                               ErreursValidation erreurs) {
        return IntStream.range(0, saisis.size()).mapToObj(rang -> erreurs.champ(() -> prefixer("niveaux[" + rang + "].",
                () -> niveau(saisis.get(rang), connus)))).flatMap(Optional::stream).toList();
    }

    private static ReglageAlerte reglage(RemplacerParametresAlertesCommande.ReglageSaisi saisi) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<TypeAlerte> connu = erreurs.champ(() -> AlertesValidation.type("type", saisi.type().orElse("")));
        if (saisi.actif().isEmpty()) {
            erreurs.ajouter("actif", ACTIF_REQUIS);
        }
        if (saisi.seuil().isEmpty()) {
            erreurs.ajouter("seuil", ReglageAlerte.SEUIL_INVALIDE);
        }
        erreurs.verifier();
        return new ReglageAlerte(connu.orElseThrow(), saisi.actif().orElseThrow(), saisi.seuil().orElseThrow());
    }

    private static NiveauCritique niveau(RemplacerParametresAlertesCommande.NiveauSaisi saisi, Connus connus) {
        ErreursValidation erreurs = new ErreursValidation();
        if (saisi.denree().isEmpty()) {
            erreurs.ajouter("denreeId", DENREE_REQUISE);
        } else if (!connus.denrees().contains(saisi.denree().get())) {
            erreurs.ajouter("denreeId", DENREE_INCONNUE);
        }
        if (saisi.site().filter(site -> !connus.sites().contains(site)).isPresent()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        // Une quantité absente est refusée comme une quantité invalide, sur le même champ.
        Optional<NiveauCritique> niveau = erreurs.champ(() -> new NiveauCritique(saisi.denree().orElse(AUCUNE_DENREE), saisi.site(),
                saisi.quantite().orElse(BigDecimal.ONE.negate())));
        erreurs.verifier();
        return niveau.orElseThrow();
    }

    private static <T> T prefixer(String prefixe, Supplier<T> construction) {
        try {
            return construction.get();
        } catch (ValidationEchouee echec) {
            throw new ValidationEchouee(echec.erreurs().stream().map(erreur -> new ErreurChamp(prefixe + erreur.champ(), erreur.code()))
                    .toList());
        }
    }
}
