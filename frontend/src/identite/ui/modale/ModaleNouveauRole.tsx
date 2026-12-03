import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerRole } from "../../application/cas-utilisation/useCommandesAcces";
import { usePermissions } from "../../application/cas-utilisation/useLecturesAcces";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Création d'un rôle (MT-07, CA-6) : cases à cocher des permissions définies par le logiciel. */
export function ModaleNouveauRole({ onFermer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const permissions = usePermissions();
  const creation = useCreerRole();
  const code = creation.error instanceof ErreurApi ? creation.error.erreurDuChamp("permissions") : undefined;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate({
      code: valeurDuChamp(donnees, "code").trim().toLowerCase(),
      nom: valeurDuChamp(donnees, "nom"),
      permissions: donnees.getAll("permissions").filter((valeur): valeur is string => typeof valeur === "string"),
    }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("identite.roles.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("identite.champ.code")} aide={t("identite.roles.creation.aideCode")} nom="code"
          erreur={creation.error} />
        <ChampFormulaire libelle={t("identite.champ.nom")} nom="nom" erreur={creation.error} />
        <fieldset aria-describedby={code === undefined ? undefined : `${id}-erreur`}>
          <legend>{t("identite.roles.creation.permissions")}</legend>
          {(permissions.data ?? []).map((permission) => (
            <label key={permission} className="case">
              <input type="checkbox" name="permissions" value={permission} /> {permission}
            </label>
          ))}
        </fieldset>
        {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        <button type="submit" disabled={creation.isPending}>{t("identite.roles.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
