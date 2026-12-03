import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCompleterRubriques } from "../../application/cas-utilisation/useIncident";
import type { Rubriques } from "../../domaine/modele/Incident";
import { depuisSaisieLocale, versSaisieLocale } from "../../domaine/regle/saisieDate";

/** Nombre de personnes saisi ; vide ou non entier : -1, refusé par le serveur. */
const nombre = (texte: string) => (Number.isInteger(Number(texte)) && texte.trim() !== "" ? Number(texte) : -1);

/** Compléter les six rubriques au fil de l'enquête (ST-12 a, règle 4), à partir des valeurs actuelles. */
export function ModaleRubriques({ id, rubriques, onFermer }: { readonly id: string; readonly rubriques: Rubriques; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const completer = useCompleterRubriques(id);
  /** Le serveur juge les six rubriques ensemble (cohérence de la période et des nombres) : son message vise le formulaire entier. */
  const erreurGlobale = completer.error instanceof ErreurApi ? completer.error.erreurDuChamp("rubriques") : undefined;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const d = new FormData(evenement.currentTarget);
    completer.mutate({ renseignementsVises: valeurDuChamp(d, "renseignementsVises"), circonstances: valeurDuChamp(d, "circonstances"),
      periodeDebut: depuisSaisieLocale(valeurDuChamp(d, "periodeDebut")), periodeFin: depuisSaisieLocale(valeurDuChamp(d, "periodeFin")),
      priseConnaissance: depuisSaisieLocale(valeurDuChamp(d, "priseConnaissance")), personnesConcernees: nombre(valeurDuChamp(d, "personnesConcernees")),
      personnesAuQuebec: nombre(valeurDuChamp(d, "personnesAuQuebec")), mesures: valeurDuChamp(d, "mesures") }, { onSuccess: onFermer });
  };
  const champ = (nom: keyof Rubriques, type?: "datetime-local") => (
    <ChampFormulaire libelle={t(`incident.rubriques.${nom}`)} nom={nom} erreur={completer.error} {...(type === undefined ? {} : { type })}
      valeurInitiale={type === undefined ? String(rubriques[nom]) : versSaisieLocale(String(rubriques[nom]))} />
  );
  return (
    <ModaleDialogue titre={t("incident.fiche.completer")} onFermer={onFermer}>
      {completer.isError && <AlerteErreur erreur={completer.error} />}
      {erreurGlobale !== undefined && <p className="erreur-champ">{t(`commun.erreur.${erreurGlobale}`)}</p>}
      <form onSubmit={soumettre} noValidate>
        {champ("renseignementsVises")}{champ("circonstances")}{champ("periodeDebut", "datetime-local")}{champ("periodeFin", "datetime-local")}
        {champ("priseConnaissance", "datetime-local")}{champ("personnesConcernees")}{champ("personnesAuQuebec")}{champ("mesures")}
        <button type="submit" className="principal" disabled={completer.isPending}>{t("incident.fiche.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
