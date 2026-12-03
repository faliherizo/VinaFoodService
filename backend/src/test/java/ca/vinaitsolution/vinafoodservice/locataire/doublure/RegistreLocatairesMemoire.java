package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

/** Doublure de lecture du registre des tenants, paginée comme l'adaptateur. */
public class RegistreLocatairesMemoire implements LocataireLecture {

    private final List<LocataireVue> locataires = new ArrayList<>();

    /** Inscrit un tenant actif ou suspendu ; rend son identifiant. */
    public LocataireId inscrire(String code, boolean estActif) {
        UUID id = UUID.randomUUID();
        locataires.add(new LocataireVue(id, code, "Tenant " + code, List.of("fr-CA"), "America/Toronto", "admin",
                estActif ? Optional.empty() : Optional.of("Contrat suspendu")));
        return new LocataireId(id);
    }

    /** Inscrit ce nombre de tenants actifs (plus d'une page du registre). */
    public void inscrireActifs(int nombre) {
        IntStream.range(0, nombre).forEach(rang -> inscrire("lot-" + rang, true));
    }

    @Override
    public Page<LocataireVue> lister(Pagination pagination) {
        List<LocataireVue> elements = locataires.stream().skip(pagination.decalage()).limit(pagination.taille()).toList();
        return new Page<>(elements, pagination.page(), pagination.taille(), locataires.size());
    }

    @Override
    public Optional<LocataireVue> parIdentifiant(LocataireId id) {
        return locataires.stream().filter(vue -> vue.id().equals(id.valeur())).findFirst();
    }
}
