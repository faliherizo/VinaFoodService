package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.TypeStructureReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.OrganisationMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerTypesStructureRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerTypesStructureGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Types de site et de lieu de stockage proposés à la création et affichés dans les listes (VF-01a, CA-4). */
@RestController
public class TypeStructureController {

    private final ContexteLocataire contexte;
    private final ListerTypesStructureGestionnaire liste;

    public TypeStructureController(ContexteLocataire contexte, ListerTypesStructureGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping("/api/v1/installations/types")
    @ReferentielBorne
    public List<TypeStructureReponse> typesSite() {
        return lister(UsageCatalogue.TYPES_SITE);
    }

    @GetMapping("/api/v1/installations/types-lieux")
    @ReferentielBorne
    public List<TypeStructureReponse> typesLieux() {
        return lister(UsageCatalogue.TYPES_LIEU);
    }

    private List<TypeStructureReponse> lister(UsageCatalogue usage) {
        return liste.traiter(new ListerTypesStructureRequete(contexte.locataireId(), usage)).stream()
                .map(OrganisationMappeur::type).toList();
    }
}
