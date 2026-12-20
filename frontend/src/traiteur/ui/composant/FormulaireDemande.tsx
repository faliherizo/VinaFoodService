import type { ReactNode, SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { MaDemande, ReferencesTraiteur, SaisieDemande } from "../../domaine/modele/Traiteur";
import { enVigueur } from "../../domaine/regle/traiteur";
import { ChampsAvisCourriel } from "./ChampsAvisCourriel";
import { ChampTraiteur } from "./ChampTraiteur";

interface Proprietes {
  readonly references: ReferencesTraiteur;
  readonly erreur: unknown;
  /** Libellé accessible du formulaire. */
  readonly libelle: string;
  readonly libelleEnvoi: string;
  readonly enCours: boolean;
  /** Demande modifiée ; absente pour une nouvelle demande, qui choisit aussi son site. */
  readonly demande?: MaDemande;
  readonly onSoumettre: (saisie: SaisieDemande & { readonly siteId: string }) => void;
  /** Commandes ajoutées après l'envoi (ex. « Annuler »). */
  readonly children?: ReactNode;
}

interface ValeursInitiales {
  readonly typeTraiteurId: string;
  readonly date: string;
  readonly heure: string;
  readonly personnes: string;
  readonly lieu: string;
  readonly restrictions: string;
  readonly remarques: string;
}

const VIDES: ValeursInitiales = { typeTraiteurId: "", date: "", heure: "", personnes: "", lieu: "", restrictions: "", remarques: "" };

/** Valeurs de la demande modifiée, telles que les champs les affichent. */
function valeursDe(demande: MaDemande): ValeursInitiales {
  return { typeTraiteurId: demande.typeTraiteurId, date: demande.date, heure: demande.heure.slice(0, 5),
    personnes: String(demande.personnes), lieu: demande.lieu, restrictions: demande.restrictions ?? "", remarques: demande.remarques ?? "" };
}

/** Saisie lue des champs du formulaire ; la case de consentement n'est transmise que cochée. */
function saisieDe(donnees: FormData): SaisieDemande & { readonly siteId: string } {
  return { siteId: valeurDuChamp(donnees, "siteId"), typeTraiteurId: valeurDuChamp(donnees, "typeTraiteurId"),
    date: valeurDuChamp(donnees, "date"), heure: valeurDuChamp(donnees, "heure"), personnes: valeurDuChamp(donnees, "personnes"),
    lieu: valeurDuChamp(donnees, "lieu"), restrictions: valeurDuChamp(donnees, "restrictions"),
    remarques: valeurDuChamp(donnees, "remarques"), courrielAvis: valeurDuChamp(donnees, "courrielAvis"),
    consentementAvis: donnees.get("consentementAvis") === "on" };
}

/**
 * Formulaire en une colonne de la maquette 20 : type de service, date, heure, personnes, lieu, restrictions, remarques ; avis par
 * courriel si le tenant l'offre, ou si une adresse est déjà donnée (elle reste modifiable et retirable).
 */
export function FormulaireDemande({ references, erreur, libelle, libelleEnvoi, enCours, demande, onSoumettre, children }: Proprietes) {
  const { t, i18n } = useTranslation();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onSoumettre(saisieDe(new FormData(evenement.currentTarget)));
  };
  const types = enVigueur(references.typesTraiteur).map((type) => ({ valeur: type.id,
    libelle: libelleTraduit(type.libelles, i18n.language, type.code) }));
  const initiales = demande === undefined ? VIDES : valeursDe(demande);
  const sites = references.sites.map((site) => ({ valeur: site.id, libelle: site.nom }));
  const courrielInitial = demande?.courrielAvis ?? "";
  const offreAvis = references.avisCourrielResident || courrielInitial !== "";
  return (
    <form onSubmit={soumettre} noValidate aria-label={libelle} className="formulaire-traiteur">
      {demande === undefined && (
        <ChampSelection libelle={t("traiteur.demande.site")} nom="siteId" options={sites} optionVide={t("traiteur.choisir")}
          valeurInitiale={sites.length === 1 ? sites.map((site) => site.valeur).join("") : ""} erreur={erreur} />
      )}
      <ChampSelection libelle={t("traiteur.demande.type")} nom="typeTraiteurId" options={types} optionVide={t("traiteur.choisir")}
        valeurInitiale={initiales.typeTraiteurId} erreur={erreur} />
      <ChampTraiteur libelle={t("traiteur.demande.date")} nom="date" type="date" valeurInitiale={initiales.date} erreur={erreur}
        aide={t("traiteur.demande.aideDelai", { heures: references.delaiMinimalHeures })} />
      <ChampTraiteur libelle={t("traiteur.demande.heure")} nom="heure" type="time" valeurInitiale={initiales.heure}
        erreur={erreur} />
      <ChampTraiteur libelle={t("traiteur.demande.personnes")} nom="personnes" type="number"
        valeurInitiale={initiales.personnes} erreur={erreur} />
      <ChampTraiteur libelle={t("traiteur.demande.lieu")} nom="lieu" valeurInitiale={initiales.lieu} erreur={erreur} />
      <ChampTraiteur libelle={t("traiteur.demande.restrictions")} nom="restrictions" multiligne
        aide={t("traiteur.demande.aideRestrictions")} valeurInitiale={initiales.restrictions} erreur={erreur} />
      <ChampTraiteur libelle={t("traiteur.demande.remarques")} nom="remarques" multiligne valeurInitiale={initiales.remarques}
        erreur={erreur} />
      {offreAvis && <ChampsAvisCourriel erreur={erreur} courrielInitial={courrielInitial} />}
      <div className="actions colonne">
        <button type="submit" disabled={enCours}>{libelleEnvoi}</button>
        {children}
      </div>
    </form>
  );
}
