import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useInscrireUtilisateur } from "../../application/cas-utilisation/useCommandesAcces";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Inscription d'un utilisateur, sans aucun rôle (MT-07). */
export function ModaleNouvelUtilisateur({ onFermer }: Proprietes) {
  const { t } = useTranslation();
  const inscription = useInscrireUtilisateur();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    inscription.mutate({ sujet: valeurDuChamp(donnees, "sujet").trim(), nomAffiche: valeurDuChamp(donnees, "nomAffiche") },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("identite.utilisateurs.creation.titre")} onFermer={onFermer}>
      {inscription.isError && <AlerteErreur erreur={inscription.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("identite.champ.sujet")} aide={t("identite.utilisateurs.creation.aideSujet")} nom="sujet"
          erreur={inscription.error} />
        <ChampFormulaire libelle={t("identite.champ.nomAffiche")} nom="nomAffiche" erreur={inscription.error} />
        <button type="submit" disabled={inscription.isPending}>{t("identite.utilisateurs.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
