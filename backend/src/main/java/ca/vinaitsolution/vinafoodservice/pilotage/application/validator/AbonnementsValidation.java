package ca.vinaitsolution.vinafoodservice.pilotage.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerMesAbonnementsCommande.CibleSaisie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Cibles saisies d'un abonnement (VF-50) : un site hors de ceux admis rend 404 avant toute autre erreur (ADR 0101) ; puis, par
 * champ indexé, un type absent, inconnu, non suivi sur le site visé, ou une cible en double ; au plus
 * {@value AbonnementAlertes#CIBLES_MAX} cibles.
 */
public final class AbonnementsValidation {

    public static final String TYPE_REQUIS = "pilotage.abonnement.type-requis";
    public static final String TYPE_ILLISIBLE = "pilotage.abonnement.type-illisible";
    public static final String DOUBLON = "pilotage.abonnement.doublon";
    public static final String TROP_DE_CIBLES = "pilotage.abonnement.trop-de-cibles";

    private AbonnementsValidation() {
    }

    /** Sites qu'une cible peut nommer et types suivis sur chacun ; {@code tousLesSites} : types d'une cible sans site. */
    public record Admis(Map<UUID, Set<TypeAlerte>> parSite, Set<TypeAlerte> tousLesSites) {

        public Admis {
            parSite = Map.copyOf(parSite);
            tousLesSites = Set.copyOf(tousLesSites);
        }

        Set<TypeAlerte> types(Optional<UUID> site) {
            return site.map(parSite::get).orElse(tousLesSites);
        }
    }

    /**
     * @throws SitePilotageIntrouvable si une cible nomme un site non admis
     * @throws ValidationEchouee        sur le nombre de cibles, ou par cible
     */
    public static List<CibleAbonnement> cibles(List<CibleSaisie> saisies, Admis admis) {
        Objects.requireNonNull(admis, "admis");
        if (saisies.size() > AbonnementAlertes.CIBLES_MAX) {
            throw ValidationEchouee.surLeChamp("cibles", TROP_DE_CIBLES);
        }
        if (saisies.stream().flatMap(saisie -> saisie.site().stream()).anyMatch(site -> !admis.parSite().containsKey(site))) {
            throw new SitePilotageIntrouvable();
        }
        ErreursValidation erreurs = new ErreursValidation();
        Set<CibleAbonnement> retenues = new HashSet<>();
        List<CibleAbonnement> cibles = new ArrayList<>();
        for (int rang = 0; rang < saisies.size(); rang++) {
            CibleSaisie saisie = saisies.get(rang);
            String champ = "cibles[" + rang + "]";
            type(saisie, champ, erreurs).ifPresent(type -> {
                CibleAbonnement cible = new CibleAbonnement(saisie.site(), type);
                if (!admis.types(saisie.site()).contains(type)) {
                    erreurs.ajouter(champ + ".type", TYPE_ILLISIBLE);
                } else if (!retenues.add(cible)) {
                    erreurs.ajouter(champ, DOUBLON);
                } else {
                    cibles.add(cible);
                }
            });
        }
        erreurs.verifier();
        return cibles;
    }

    private static Optional<TypeAlerte> type(CibleSaisie saisie, String champ, ErreursValidation erreurs) {
        if (saisie.type().filter(type -> !type.isBlank()).isEmpty()) {
            erreurs.ajouter(champ + ".type", TYPE_REQUIS);
            return Optional.empty();
        }
        return erreurs.champ(() -> AlertesValidation.type(champ + ".type", saisie.type().orElseThrow()));
    }
}
