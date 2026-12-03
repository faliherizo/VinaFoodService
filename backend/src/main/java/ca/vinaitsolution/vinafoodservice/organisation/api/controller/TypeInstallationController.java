package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.TypeInstallationReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.OrganisationMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerTypesInstallationRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerTypesInstallationGestionnaire;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Types d'installation proposés à la création et affichés dans la liste (MT-04, CA-7). */
@RestController
public class TypeInstallationController {

    private final ContexteLocataire contexte;
    private final ListerTypesInstallationGestionnaire liste;

    public TypeInstallationController(ContexteLocataire contexte, ListerTypesInstallationGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping("/api/v1/installations/types")
    @ReferentielBorne
    public List<TypeInstallationReponse> lister() {
        return liste.traiter(new ListerTypesInstallationRequete(contexte.locataireId())).stream()
                .map(OrganisationMappeur::type).toList();
    }
}
