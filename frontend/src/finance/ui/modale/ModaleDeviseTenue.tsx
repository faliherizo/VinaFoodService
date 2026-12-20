import { type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRemplacerDeviseTenue } from "../../application/cas-utilisation/useBudgets";
import type { ParametresDevise } from "../../domaine/modele/Budgets";
import { ErreursRestantes } from "../composant/ErreurDeChamp";

/** Devise de tenue des livres (VF-44, `finance.parametrer`) : refusée par le serveur dès qu'un budget ou une écriture existe. */
export function ModaleDeviseTenue({ parametres, onEnregistre, onFermer }: { readonly parametres: ParametresDevise;
  readonly onEnregistre: (message: string) => void; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const remplacement = useRemplacerDeviseTenue();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    remplacement.mutate({ devise: valeurDuChamp(new FormData(evenement.currentTarget), "deviseTenue"), parametres },
      { onSuccess: () => onEnregistre(t("budgets.annonce.deviseTenue")) });
  };
  return (
    <ModaleDialogue titre={t("budgets.devises.titreTenue")} onFermer={onFermer}>
      <form onSubmit={enregistrer} noValidate>
        <ChampFormulaire libelle={t("budgets.devises.champTenue")} nom="deviseTenue" aide={t("budgets.devises.aideTenue")}
          erreur={remplacement.error} valeurInitiale={parametres.deviseTenue} />
        <ErreursRestantes erreur={remplacement.error} champs={(champ) => champ === "deviseTenue"} />
        <div className="actions">
          <button type="submit" disabled={remplacement.isPending}>{t("budgets.devises.enregistrerTenue")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
