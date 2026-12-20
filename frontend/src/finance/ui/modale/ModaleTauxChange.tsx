import { type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAjouterTauxChange } from "../../application/cas-utilisation/useBudgets";
import { ErreursRestantes } from "../composant/ErreurDeChamp";

const CHAMPS = ["devise", "dateEffet", "taux"] as const;

/** Ajout d'un taux daté vers la devise de tenue (VF-44, `finance.parametrer`) ; chaque refus est nommé sous son champ. */
export function ModaleTauxChange({ aujourdhui, onEnregistre, onFermer }: { readonly aujourdhui: string;
  readonly onEnregistre: (message: string) => void; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const ajout = useAjouterTauxChange();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    ajout.mutate({ devise: valeurDuChamp(formulaire, "devise"), dateEffet: valeurDuChamp(formulaire, "dateEffet"),
      taux: valeurDuChamp(formulaire, "taux") }, { onSuccess: () => onEnregistre(t("budgets.annonce.taux")) });
  };
  return (
    <ModaleDialogue titre={t("budgets.devises.titreTaux")} onFermer={onFermer}>
      <form onSubmit={enregistrer} noValidate>
        <ChampFormulaire libelle={t("budgets.devises.champDevise")} nom="devise" aide={t("budgets.devises.aideDevise")} erreur={ajout.error} />
        <ChampFormulaire libelle={t("budgets.devises.champDate")} nom="dateEffet" type="date" erreur={ajout.error} valeurInitiale={aujourdhui} />
        <ChampFormulaire libelle={t("budgets.devises.champTaux")} nom="taux" type="number" aide={t("budgets.devises.aideTaux")}
          erreur={ajout.error} />
        <ErreursRestantes erreur={ajout.error} champs={(champ) => (CHAMPS as readonly string[]).includes(champ)} />
        <div className="actions">
          <button type="submit" disabled={ajout.isPending}>{t("budgets.devises.enregistrerTaux")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
