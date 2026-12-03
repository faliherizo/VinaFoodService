import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAjouterPlage } from "../../application/cas-utilisation/useAnnuaire";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Ajout d'une plage réseau interne (CIDR, VM-06 CA-7) : une plage trop large ou déjà déclarée est refusée et dite sous le champ. */
export function ModaleNouvellePlage({ onFermer }: Proprietes) {
  const { t } = useTranslation();
  const ajout = useAjouterPlage();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    ajout.mutate({ plage: valeurDuChamp(donnees, "plage").trim(), libelle: valeurDuChamp(donnees, "libelle").trim() },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("annuaire.reseaux.creation.titre")} onFermer={onFermer}>
      {ajout.isError && <AlerteErreur erreur={ajout.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("annuaire.reseaux.colonne.plage")} nom="plage" erreur={ajout.error}
          aide={t("annuaire.reseaux.creation.aidePlage")} />
        <ChampFormulaire libelle={t("annuaire.reseaux.colonne.libelle")} nom="libelle" erreur={ajout.error} />
        <button type="submit" disabled={ajout.isPending}>{t("annuaire.reseaux.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
