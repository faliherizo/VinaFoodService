import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";

interface Proprietes {
  readonly titre: string;
  readonly avertissement: string;
  readonly action: string;
  readonly erreur: unknown;
  readonly enCours: boolean;
  /** Champ du code de confirmation (destruction) ; absent pour une suspension. */
  readonly avecCode: boolean;
  readonly onValider: (motif: string, code: string) => void;
  readonly onFermer: () => void;
}

/** Modale motivée de la console : suspension (motif) ou demande de destruction (motif et code du tenant retapé). */
export function ModaleMotif({ titre, avertissement, action, erreur, enCours, avecCode, onValider, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onValider(valeurDuChamp(donnees, "motif"), valeurDuChamp(donnees, "codeConfirmation"));
  };
  return (
    <ModaleDialogue titre={titre} onFermer={onFermer}>
      <p>{avertissement}</p>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("plateforme.champs.motif")} nom="motif" erreur={erreur} aide={t("plateforme.aideMotif")} />
        {avecCode && <ChampFormulaire libelle={t("plateforme.champs.codeConfirmation")} nom="codeConfirmation" erreur={erreur} />}
        <button type="submit" className="principal" disabled={enCours}>{action}</button>
      </form>
    </ModaleDialogue>
  );
}
