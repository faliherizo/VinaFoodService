import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerFormulaire, useRedigerFormulaire } from "../../application/cas-utilisation/useFormulaires";
import type { CatalogueTenant, Formulaire } from "../../domaine/modele/Formulaire";
import { champsSaisis, EditeurChamps } from "../composant/EditeurChamps";

interface Proprietes {
  readonly catalogues: readonly CatalogueTenant[];
  readonly onFermer: () => void;
}

/** Nouveau formulaire (MT-06 b, règle 1) : code, libellé, champs ; version 1 en brouillon. */
export function ModaleFormulaire({ catalogues, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const creation = useCreerFormulaire();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate({ code: valeurDuChamp(donnees, "code"), libelleFr: valeurDuChamp(donnees, "libelles"),
      champs: champsSaisis(donnees, Number(valeurDuChamp(donnees, "nombreChamps"))) }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("configuration.formulaire.nouveau")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("configuration.formulaire.code")} nom="code" erreur={creation.error} />
        <ChampFormulaire libelle={t("configuration.formulaire.libelle")} nom="libelles" erreur={creation.error} />
        <EditeurChamps erreur={creation.error} catalogues={catalogues} initiaux={[]} />
        <button type="submit" disabled={creation.isPending}>{t("configuration.formulaire.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

/** Rédaction du brouillon ou de la version suivante (MT-06 b, règle 2), à partir des champs de la dernière version. */
export function ModaleBrouillon({ catalogues, formulaire, onFermer }: Proprietes & { readonly formulaire: Formulaire }) {
  const { t } = useTranslation();
  const redaction = useRedigerFormulaire(formulaire.id);
  const derniere = formulaire.versions.at(-1);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    redaction.mutate(champsSaisis(donnees, Number(valeurDuChamp(donnees, "nombreChamps"))), { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("configuration.formulaire.rediger", { code: formulaire.code })} onFermer={onFermer}>
      {redaction.isError && <AlerteErreur erreur={redaction.error} />}
      <form onSubmit={soumettre} noValidate>
        <EditeurChamps erreur={redaction.error} catalogues={catalogues} initiaux={derniere?.champs ?? []} />
        <button type="submit" disabled={redaction.isPending}>{t("configuration.formulaire.enregistrerBrouillon")}</button>
      </form>
    </ModaleDialogue>
  );
}
