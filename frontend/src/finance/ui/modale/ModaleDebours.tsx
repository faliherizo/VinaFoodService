import { type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useSaisirDebours } from "../../application/cas-utilisation/useBudgets";
import type { CompteAPayer } from "../../domaine/modele/Budgets";
import { ErreursRestantes } from "../composant/ErreurDeChamp";
import { useFormatDevise } from "../composant/useFormatsControle";

const CHAMPS = ["date", "montant", "reference"] as const;

/** Paiement constaté d'une facture (`finance.budget.saisir`) : au plus son solde, daté au plus aujourd'hui. */
export function ModaleDebours({ compte, aujourdhui, onSaisi, onFermer }: { readonly compte: CompteAPayer; readonly aujourdhui: string;
  readonly onSaisi: (message: string) => void; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  const saisie = useSaisirDebours();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    saisie.mutate({ factureId: compte.factureId, saisie: { date: valeurDuChamp(formulaire, "date"), montant: valeurDuChamp(formulaire, "montant"),
      reference: valeurDuChamp(formulaire, "reference") } }, { onSuccess: () => onSaisi(t("budgets.annonce.debours", { numero: compte.numero })) });
  };
  return (
    <ModaleDialogue titre={t("budgets.debours.titre", { numero: compte.numero })} onFermer={onFermer}>
      <p>{t("budgets.debours.solde", { fournisseur: compte.fournisseurNom, solde: devise(compte.solde, compte.devise) })}</p>
      <form onSubmit={enregistrer} noValidate>
        <ChampFormulaire libelle={t("budgets.debours.date")} nom="date" type="date" erreur={saisie.error} valeurInitiale={aujourdhui} />
        <ChampFormulaire libelle={t("budgets.debours.montant")} nom="montant" erreur={saisie.error} aide={t("budgets.debours.aideMontant")}
          valeurInitiale={compte.solde.toFixed(2)} />
        <ChampFormulaire libelle={t("budgets.debours.reference")} nom="reference" erreur={saisie.error} aide={t("budgets.debours.aideReference")} />
        <ErreursRestantes erreur={saisie.error} champs={(champ) => (CHAMPS as readonly string[]).includes(champ)} />
        <div className="actions">
          <button type="submit" disabled={saisie.isPending}>{t("budgets.debours.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
