import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAjouterPrixConvenu } from "../../application/cas-utilisation/useTarification";
import type { ContratDetail } from "../../domaine/modele/Tarification";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly contrat: ContratDetail;
  readonly onFermer: () => void;
}

/**
 * Prix convenu au contrat (VF-03, CA-10 ; EF-43) : le code produit d'un article du fournisseur du contrat, le prix et la tolérance ;
 * ajouté sur la version lue du contrat.
 */
export function ModaleNouveauPrixConvenu({ contrat, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const ajout = useAjouterPrixConvenu(contrat.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    ajout.mutate({ version: contrat.version, saisie: { codeProduit: valeurDuChamp(donnees, "codeProduit"),
      prix: valeurDuChamp(donnees, "prix"), tolerance: valeurDuChamp(donnees, "tolerance") } }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("tarification.prixConvenu.titre", { numero: contrat.numero })} onFermer={onFermer}>
      {ajout.isError && <AlerteEcriture erreur={ajout.error} onRechargee={ajout.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("tarification.prixConvenu.codeProduit")} aide={t("tarification.prixConvenu.aideCode")}
          nom="codeProduit" erreur={ajout.error} />
        <ChampFormulaire libelle={t("tarification.prixConvenu.prix")} nom="prix" erreur={ajout.error} />
        <ChampFormulaire libelle={t("tarification.prixConvenu.tolerance")} nom="tolerance" erreur={ajout.error} />
        <button type="submit" disabled={ajout.isPending}>{t("tarification.prixConvenu.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
