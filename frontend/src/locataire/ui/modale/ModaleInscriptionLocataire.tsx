import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useInscrireLocataire } from "../../application/cas-utilisation/useCommandesPlateforme";

const LANGUES = ["fr-CA", "en-CA"];

/** Inscription d'un tenant (MT-01 bis, règle 3) : erreurs par champ, langues livrées (fr-CA obligatoire). */
export function ModaleInscriptionLocataire({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const id = useId();
  const inscrire = useInscrireLocataire();
  const codeLangues = inscrire.error instanceof ErreurApi ? inscrire.error.erreurDuChamp("languesActives") : undefined;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    inscrire.mutate({ code: valeurDuChamp(donnees, "code"), nom: valeurDuChamp(donnees, "nom"), fuseauHoraire: valeurDuChamp(donnees, "fuseauHoraire"),
      administrateurInitial: valeurDuChamp(donnees, "administrateurInitial"), languesActives: donnees.getAll("languesActives").map(String) },
    { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("plateforme.inscription.titre")} onFermer={onFermer}>
      {inscrire.isError && <AlerteErreur erreur={inscrire.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("plateforme.champs.code")} nom="code" erreur={inscrire.error} aide={t("plateforme.inscription.aideCode")} />
        <ChampFormulaire libelle={t("plateforme.champs.nom")} nom="nom" erreur={inscrire.error} />
        <fieldset aria-describedby={codeLangues === undefined ? undefined : `${id}-erreur`}>
          <legend>{t("plateforme.champs.langues")}</legend>
          {LANGUES.map((langue) => (
            <label key={langue} className="case"><input type="checkbox" name="languesActives" value={langue} defaultChecked={langue === "fr-CA"} />
              {t(`plateforme.langues.${langue}`)}</label>
          ))}
        </fieldset>
        {codeLangues !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${codeLangues}`)}</p>}
        <ChampFormulaire libelle={t("plateforme.champs.fuseau")} nom="fuseauHoraire" erreur={inscrire.error} valeurInitiale="America/Toronto" />
        <ChampFormulaire libelle={t("plateforme.champs.administrateur")} nom="administrateurInitial" erreur={inscrire.error}
          aide={t("plateforme.inscription.aideAdministrateur")} />
        <button type="submit" className="principal" disabled={inscrire.isPending}>{t("plateforme.inscription.inscrire")}</button>
      </form>
    </ModaleDialogue>
  );
}
