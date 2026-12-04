import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDefinirProtectionAdministration } from "../../application/cas-utilisation/useFederation";
import type { ProtectionAdministration } from "../../domaine/modele/Federation";

interface Proprietes {
  readonly protection: ProtectionAdministration;
  readonly onFermer: () => void;
}

/**
 * Protection des fonctions d'administration (VF-26, CA-6, ENF-10) : la preuve attendue est la valeur `amr` ou `acrs` que le fournisseur
 * fédéré du client place dans le jeton. L'exiger depuis une session qui n'en porte pas la preuve est refusé (422), pour ne pas s'exclure.
 */
export function ModaleProtectionAdministration({ protection, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const definition = useDefinirProtectionAdministration();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    definition.mutate({ secondFacteurExige: donnees.get("secondFacteurExige") === "on", preuve: valeurDuChamp(donnees, "preuve").trim() },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("federation.protection.modification")} onFermer={onFermer}>
      {definition.isError && <AlerteErreur erreur={definition.error} />}
      <form onSubmit={soumettre} noValidate>
        <label className="case">
          <input type="checkbox" name="secondFacteurExige" defaultChecked={protection.secondFacteurExige} />
          {t("federation.protection.exiger")}
        </label>
        <ChampFormulaire libelle={t("federation.protection.preuve")} nom="preuve" erreur={definition.error}
          aide={t("federation.protection.aidePreuve")} valeurInitiale={protection.preuve} />
        <button type="submit" disabled={definition.isPending}>{t("federation.protection.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
