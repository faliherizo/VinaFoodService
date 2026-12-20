package ca.vinaitsolution.vinafoodservice.configuration.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.ContenuProfilCommande;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ContenuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Profil du tableau de bord demandé (VF-52) : toutes les erreurs ensemble, par champ — nom (1 à 80 caractères), priorité (1 à 99),
 * rôles (au plus 50 ; chacun un rôle du tenant, pas déjà rattaché à un autre profil, sans doublon), indicateurs.
 */
public final class ProfilCompositionValidation {

    public static final String NOM_INVALIDE = "configuration.tableau.profil-nom-invalide";
    public static final String PRIORITE_INVALIDE = "configuration.tableau.profil-priorite-invalide";
    public static final String ROLES_TROP_NOMBREUX = "configuration.tableau.profil-roles-trop-nombreux";
    public static final String ROLE_INCONNU = "configuration.tableau.role-inconnu";
    public static final String ROLE_DEJA_RATTACHE = "configuration.tableau.role-deja-rattache";
    public static final String ROLE_EN_DOUBLE = "configuration.tableau.role-en-double";

    /** Rôles du tenant, et ceux déjà rattachés à un autre profil que celui qu'on écrit. */
    public record Admis(Set<UUID> rolesDuTenant, Set<UUID> rolesPris) {

        public Admis {
            rolesDuTenant = Set.copyOf(rolesDuTenant);
            rolesPris = Set.copyOf(rolesPris);
        }
    }

    private ProfilCompositionValidation() {
    }

    /** @throws ValidationEchouee avec toutes les erreurs de la demande */
    public static ContenuProfil contenu(ContenuProfilCommande demande, Admis admis) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        String nom = demande.nom().strip();
        if (!ContenuProfil.estNomValide(nom)) {
            erreurs.add(new ErreurChamp("nom", NOM_INVALIDE));
        }
        int priorite = demande.priorite().orElse(0);
        if (!ContenuProfil.estPrioriteValide(priorite)) {
            erreurs.add(new ErreurChamp("priorite", PRIORITE_INVALIDE));
        }
        Set<UUID> roles = roles(demande.roles(), admis, erreurs);
        Optional<List<IndicateurTableau>> indicateurs = IndicateursValidation.indicateurs(demande.indicateurs(), erreurs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return new ContenuProfil(nom, priorite, roles, indicateurs.orElseThrow());
    }

    private static Set<UUID> roles(List<String> demandes, Admis admis, List<ErreurChamp> erreurs) {
        if (demandes.size() > ContenuProfil.ROLES_MAX) {
            erreurs.add(new ErreurChamp("roles", ROLES_TROP_NOMBREUX));
            return Set.of();
        }
        Set<UUID> roles = new HashSet<>();
        for (int rang = 0; rang < demandes.size(); rang++) {
            refus(demandes.get(rang), admis, roles).ifPresent(new ChampIndexe(rang, erreurs)::ajouter);
        }
        return roles;
    }

    /** Le refus du rôle demandé, ou vide s'il est admis (alors ajouté à {@code retenus}). */
    private static Optional<String> refus(String demande, Admis admis, Set<UUID> retenus) {
        Optional<UUID> role = identifiant(demande).filter(admis.rolesDuTenant()::contains);
        if (role.isEmpty()) {
            return Optional.of(ROLE_INCONNU);
        }
        if (admis.rolesPris().contains(role.get())) {
            return Optional.of(ROLE_DEJA_RATTACHE);
        }
        return retenus.add(role.get()) ? Optional.empty() : Optional.of(ROLE_EN_DOUBLE);
    }

    private static Optional<UUID> identifiant(String texte) {
        try {
            return Optional.of(UUID.fromString(texte.strip()));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }

    private record ChampIndexe(int rang, List<ErreurChamp> erreurs) {

        void ajouter(String code) {
            erreurs.add(new ErreurChamp("roles[" + rang + "]", code));
        }
    }
}
