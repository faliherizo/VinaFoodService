package ca.vinaitsolution.vinafoodservice.commun.infrastructure.identifiant.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** UUID version 4 : identifiants techniques non prédictibles (une clé ne permet pas d'en deviner une autre). */
@Component
public class GenerateurIdentifiantUuidAdaptateur implements GenerateurIdentifiant {

    @Override
    public UUID nouveau() {
        return UUID.randomUUID();
    }
}
