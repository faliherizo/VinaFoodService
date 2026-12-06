import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useSaisirPrevisionnel } from "../../application/cas-utilisation/useBudgets";
import type { SemainePrevisionnel } from "../../domaine/modele/Budgets";
import { ErreursRestantes } from "../composant/ErreurDeChamp";
import { useFormatDevise } from "../composant/useFormatsControle";

interface Proprietes {
  readonly siteId: string;
  readonly siteNom: string;
  readonly semaines: readonly SemainePrevisionnel[];
  readonly devise: string;
  readonly onSaisi: (message: string) => void;
  readonly onFermer: () => void;
}

/** Prévisionnel hebdomadaire saisi par le prestataire pour son site (EF-52) : il remplace le calcul de la semaine. */
export function ModalePrevisionnel({ siteId, siteNom, semaines, devise, onSaisi, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const montant = useFormatDevise();
  const saisie = useSaisirPrevisionnel();
  const [semaine, setSemaine] = useState(semaines.at(-1)?.semaine ?? "");
  const choisie = semaines.find((candidate) => candidate.semaine === semaine);
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    saisie.mutate({ siteId, semaine, montant: valeurDuChamp(formulaire, "montant") },
      { onSuccess: () => onSaisi(t("budgets.annonce.previsionnel", { semaine, site: siteNom })) });
  };
  return (
    <ModaleDialogue titre={t("budgets.previsionnel.titre", { site: siteNom })} onFermer={onFermer}>
      <form onSubmit={enregistrer} noValidate>
        <div className="champ">
          <label htmlFor={id}>{t("budgets.previsionnel.semaine")}</label>
          <select id={id} value={semaine} onChange={(evenement) => setSemaine(evenement.currentTarget.value)}>
            {semaines.map((candidate) => <option key={candidate.semaine} value={candidate.semaine}>{candidate.semaine}</option>)}
          </select>
        </div>
        {choisie !== undefined && <p>{t("budgets.previsionnel.calcule", { montant: montant(choisie.calcule, devise) })}</p>}
        <ChampFormulaire key={semaine} libelle={t("budgets.previsionnel.montant")} nom="montant" erreur={saisie.error}
          aide={t("budgets.previsionnel.aideMontant")} valeurInitiale={choisie === undefined ? "" : choisie.previsionnel.toFixed(2)} />
        <ErreursRestantes erreur={saisie.error} champs={(champ) => champ === "montant"} />
        <div className="actions">
          <button type="submit" disabled={saisie.isPending}>{t("budgets.previsionnel.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
