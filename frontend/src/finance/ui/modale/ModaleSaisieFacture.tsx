import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCommandeAFacturer, useSaisirFacture } from "../../application/cas-utilisation/useControlePrix";
import type { CommandeAFacturer, SaisieFacture } from "../../domaine/modele/ControlePrix";
import { ErreursRestantes } from "../composant/ErreurDeChamp";
import { useFormatNombre } from "../composant/useFormatsControle";

interface Proprietes {
  readonly devise: string;
  readonly onSaisie: (numero: string) => void;
  readonly onFermer: () => void;
}

const CHAMPS_ENTETE = new Set(["numero", "dateFacture", "devise"]);

/** Facture lue dans le formulaire : en-tête et, dans l'ordre des articles, quantité et prix facturés tels que tapés. */
function lireSaisie(formulaire: FormData, commande: CommandeAFacturer): SaisieFacture {
  return { numero: valeurDuChamp(formulaire, "numero"), dateFacture: valeurDuChamp(formulaire, "dateFacture"),
    commandeNumero: commande.numero, devise: valeurDuChamp(formulaire, "devise"),
    lignes: commande.articles.map((article, rang) => ({ denreeId: article.denreeId,
      quantiteFacturee: valeurDuChamp(formulaire, `lignes[${String(rang)}].quantiteFacturee`),
      prixFacture: valeurDuChamp(formulaire, `lignes[${String(rang)}].prixFacture`) })) };
}

/** Lignes préremplies : quantité reçue (sinon commandée) et prix de la commande, que la conseillère corrige selon la facture. */
function LignesFacture({ commande, erreur }: { readonly commande: CommandeAFacturer; readonly erreur: Error | null }) {
  const { t } = useTranslation();
  const nombre = useFormatNombre();
  return commande.articles.map((article, rang) => (
    <fieldset key={article.denreeId} className="ligne-facture">
      <legend>{`${article.designation} — ${article.codeProduit}, ${article.format}`}</legend>
      <p className="aide">{t("controlePrix.saisie.commandee", { commandee: nombre(article.quantiteCommandee),
        recue: article.quantiteRecue === null ? t("controlePrix.saisie.nonRecue") : nombre(article.quantiteRecue) })}</p>
      <ChampFormulaire libelle={t("controlePrix.saisie.quantite", { article: article.designation })} nom={`lignes[${String(rang)}].quantiteFacturee`}
        erreur={erreur} valeurInitiale={String(article.quantiteRecue ?? article.quantiteCommandee)} />
      <ChampFormulaire libelle={t("controlePrix.saisie.prix", { article: article.designation })} nom={`lignes[${String(rang)}].prixFacture`}
        erreur={erreur} valeurInitiale={String(article.prixCommande)} />
    </fieldset>
  ));
}

/** Seconde étape : en-tête de la facture et ses lignes, sur la commande chargée. */
function FormulaireFacture({ commande, devise, onSaisie }: { readonly commande: CommandeAFacturer; readonly devise: string;
  readonly onSaisie: (numero: string) => void }) {
  const { t } = useTranslation();
  const saisie = useSaisirFacture();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const facture = lireSaisie(new FormData(evenement.currentTarget), commande);
    saisie.mutate(facture, { onSuccess: () => onSaisie(facture.numero.trim()) });
  };
  return (
    <form onSubmit={enregistrer} noValidate>
      <p>{t("controlePrix.saisie.commande", { fournisseur: commande.fournisseurNom, site: commande.siteNom })}</p>
      {!commande.receptionAttestee && <p className="bandeau-info" role="note">{t("controlePrix.saisie.receptionNonAttestee")}</p>}
      <ChampFormulaire libelle={t("controlePrix.saisie.numero")} nom="numero" erreur={saisie.error} />
      <ChampFormulaire libelle={t("controlePrix.saisie.date")} nom="dateFacture" type="date" erreur={saisie.error} />
      <ChampFormulaire libelle={t("controlePrix.saisie.devise")} nom="devise" erreur={saisie.error} valeurInitiale={devise}
        aide={t("controlePrix.saisie.aideDevise")} />
      <LignesFacture commande={commande} erreur={saisie.error} />
      <ErreursRestantes erreur={saisie.error} champs={(champ) => CHAMPS_ENTETE.has(champ) || /^lignes\[\d+\]\./.test(champ)} />
      <div className="actions">
        <button type="submit" disabled={saisie.isPending}>{t("controlePrix.saisie.enregistrer")}</button>
      </div>
    </form>
  );
}

/** Saisie d'une facture fournisseur sur une commande envoyée : la commande préremplit les lignes (EF-43). */
export function ModaleSaisieFacture({ devise, onSaisie, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [tape, setTape] = useState("");
  const [numero, setNumero] = useState("");
  const commande = useCommandeAFacturer(numero);
  const charger = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setNumero(tape.trim());
  };
  return (
    <ModaleDialogue titre={t("controlePrix.saisie.titre")} onFermer={onFermer}>
      <form onSubmit={charger} className="chargement-commande">
        <div className="champ">
          <label htmlFor={id}>{t("controlePrix.saisie.numeroCommande")}</label>
          <input id={id} value={tape} onChange={(evenement) => setTape(evenement.currentTarget.value)} aria-describedby={`${id}-aide`} />
          <p id={`${id}-aide`} className="aide">{t("controlePrix.saisie.aideCommande")}</p>
        </div>
        <button type="submit">{t("controlePrix.saisie.charger")}</button>
      </form>
      {numero !== "" && commande.isPending && <p role="status">{t("commun.chargement")}</p>}
      {commande.isError && <AlerteErreur erreur={commande.error} />}
      {commande.data !== undefined && <FormulaireFacture key={commande.data.commandeId} commande={commande.data} devise={devise} onSaisie={onSaisie} />}
    </ModaleDialogue>
  );
}
