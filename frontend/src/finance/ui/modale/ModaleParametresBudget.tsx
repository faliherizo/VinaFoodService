import { type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRemplacerParametresBudget } from "../../application/cas-utilisation/useBudgets";
import type { ParametresBudget } from "../../domaine/modele/Budgets";
import { ErreursRestantes } from "../composant/ErreurDeChamp";

const CHAMPS = ["seuilAvertissement", "seuilCritique"] as const;

/** Seuils d'alerte de l'écart au budget, donnée du tenant versionnée (`finance.parametrer`). */
export function ModaleParametresBudget({ parametres, onEnregistre, onFermer }: { readonly parametres: ParametresBudget;
  readonly onEnregistre: (message: string) => void; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresBudget();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    remplacement.mutate({ saisie: { seuilAvertissement: valeurDuChamp(formulaire, "seuilAvertissement"),
      seuilCritique: valeurDuChamp(formulaire, "seuilCritique") }, version: parametres.version },
    { onSuccess: () => onEnregistre(t("budgets.annonce.parametres")) });
  };
  return (
    <ModaleDialogue titre={t("budgets.parametres.titre")} onFermer={onFermer}>
      <form onSubmit={enregistrer} noValidate>
        {CHAMPS.map((champ) => (
          <ChampFormulaire key={champ} libelle={t(`budgets.parametres.${champ}`)} nom={champ} erreur={remplacement.error}
            aide={t(`budgets.parametres.aide.${champ}`)} valeurInitiale={String(parametres[champ])} />
        ))}
        <ErreursRestantes erreur={remplacement.error} champs={(champ) => (CHAMPS as readonly string[]).includes(champ)} />
        <div className="actions">
          <button type="submit" disabled={remplacement.isPending}>{t("budgets.parametres.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
