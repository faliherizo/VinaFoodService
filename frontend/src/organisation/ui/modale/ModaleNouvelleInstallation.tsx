import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerInstallation } from "../../application/cas-utilisation/useCreerInstallation";
import { useTypesInstallation } from "../../application/cas-utilisation/useTypesInstallation";
import { normaliserCode } from "../../domaine/regle/normaliserCode";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Création d'une installation (MT-03, CA-1, CA-2), typée par le catalogue du tenant (MT-04, CA-7) ; se ferme une fois enregistrée. */
export function ModaleNouvelleInstallation({ onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const creation = useCreerInstallation();
  const types = (useTypesInstallation().data ?? []).filter((type) => type.estEnVigueur)
    .map((type) => ({ valeur: type.id, libelle: libelleTraduit(type.libelles, i18n.language, type.code) }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate(
      { code: normaliserCode(valeurDuChamp(donnees, "code")), nom: valeurDuChamp(donnees, "nom"), activeDu: valeurDuChamp(donnees, "activeDu"),
        typeId: valeurDuChamp(donnees, "typeId") },
      { onSuccess: onFermer },
    );
  };
  return (
    <ModaleDialogue titre={t("organisation.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("organisation.champ.code")} aide={t("organisation.champ.aideCode")} nom="code" erreur={creation.error} />
        <ChampFormulaire libelle={t("organisation.champ.nom")} nom="nom" erreur={creation.error} />
        <ChampFormulaire libelle={t("organisation.creation.activeDu")} aide={t("organisation.creation.aideActiveDu")} nom="activeDu"
          type="date" erreur={creation.error} />
        <ChampSelection libelle={t("organisation.creation.type")} nom="typeId" options={types} optionVide={t("organisation.type.aucun")}
          erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("organisation.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
