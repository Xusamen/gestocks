package com.cybersek.gestocks;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javafx.beans.property.*;

public class StructureDonnee {

    public static class Utilisateur {
        private final int id;
        private final String nom;
        private final String prenom;
        private final String identifiant;
        private String motDePasse;
        private String fonction;
        private int statut;

        public Utilisateur(int id, String nom, String prenom, String identifiant, String motDePasse, String fonction,
                int statut) {
            this.id = id;
            this.nom = nom;
            this.prenom = prenom;
            this.identifiant = identifiant;
            this.motDePasse = motDePasse;
            this.fonction = fonction;
            this.statut = statut;
        }

        public Utilisateur(int id, String nom, String prenom, String identifiant, String fonction,
                int statut) {
            this.id = id;
            this.nom = nom;
            this.prenom = prenom;
            this.identifiant = identifiant;
            this.fonction = fonction;
            this.statut = statut;
        }

        public Utilisateur(int id, String nom, String prenom, String identifiant, int statut) {
            this.id = id;
            this.nom = nom;
            this.prenom = prenom;
            this.identifiant = identifiant;
            this.statut = statut;
        }

        // Getters
        public int getId() {
            return id;
        }

        public String getNom() {
            return nom;
        }

        public String getPrenom() {
            return prenom;
        }

        public String getIdentifiant() {
            return identifiant;
        }

        public String getMotDePasse() {
            return motDePasse;
        }

        public String getFonction() {
            return fonction;
        }

        public String getStatut() {
            return (statut == 1) ? "Actif" : "Non-Actif";
        }
    }

    public static class Produit {
        private Long idProduit;
        private String libelleProduit;
        private String unite;
        private LocalDateTime dateCreation;

        public Produit(Long idProduit, String libelleProduit, String unite, LocalDateTime dateCreation) {
            this.idProduit = idProduit;
            this.libelleProduit = libelleProduit;
            this.unite = unite;
            this.dateCreation = dateCreation;
        }

        // Getters et Setters
        public Long getIdProduit() {
            return idProduit;
        }

        public String getLibelleProduit() {
            return libelleProduit;
        }

        public String getUnite() {
            return unite;
        }

        public LocalDateTime getDateCreation() {
            return dateCreation;
        }

        public String getDateCreationFormat() {
            if (dateCreation == null)
                return "";
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            return dateCreation.format(formatter);
        }
    }

    public static class InfoProduit {
        private Long idStock;
        private LocalDate dateAppro;
        private LocalDate datePeremption;
        private BigDecimal prixUnitaireAchat;
        private BigDecimal prixUnitaireVente;
        private int quantiteAppro;
        private int quantiteRestante;
        private String unite;
        private String etat;

        public InfoProduit(Long idStock, LocalDate dateAppro, LocalDate datePeremption,
                BigDecimal prixUnitaireAchat, BigDecimal prixUnitaireVente,
                int quantiteAppro, int quantiteRestante, String unite, String etat) {
            this.idStock = idStock;
            this.dateAppro = dateAppro;
            this.datePeremption = datePeremption;
            this.prixUnitaireAchat = prixUnitaireAchat;
            this.prixUnitaireVente = prixUnitaireVente;
            this.quantiteAppro = quantiteAppro;
            this.quantiteRestante = quantiteRestante;
            this.unite = unite;
            this.etat = etat;
        }

        // Getters bruts
        public Long getIdStock() {
            return idStock;
        }

        public LocalDate getDateAppro() {
            return dateAppro;
        }

        public LocalDate getDatePeremption() {
            return datePeremption;
        }

        public BigDecimal getPrixUnitaireAchat() {
            return prixUnitaireAchat;
        }

        public BigDecimal getPrixUnitaireVente() {
            return prixUnitaireVente;
        }

        public int getQuantiteAppro() {
            return quantiteAppro;
        }

        public int getQuantiteRestante() {
            return quantiteRestante;
        }

        public String getUnite() {
            return unite;
        }

        public String getEtat() {
            return etat;
        }

        // Getters formatés pour les dates
        public String getDateApproFormat() {
            if (dateAppro == null)
                return "";
            return dateAppro.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }

        public String getDatePeremptionFormat() {
            if (datePeremption == null)
                return "";
            return datePeremption.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
    }

    public static class InventaireStocks {
        private Long idProduit;
        private String nomProduit;
        private int stockTotal;
        private String unite;
        private BigDecimal valeurStock;
        private LocalDate dateDernierAppro;

        public InventaireStocks(Long idProduit, String nomProduit, int stockTotal, String unite, BigDecimal valeurStock,
                LocalDate dateDernierAppro) {
            this.idProduit = idProduit;
            this.nomProduit = nomProduit;
            this.stockTotal = stockTotal;
            this.unite = unite;
            this.valeurStock = valeurStock;
            this.dateDernierAppro = dateDernierAppro;
        }

        // Getters bruts
        public Long getIdProduit() {
            return idProduit;
        }

        public String getNomProduit() {
            return nomProduit;
        }

        public int getStockTotal() {
            return stockTotal;
        }

        public String getUnite() {
            return unite;
        }

        public BigDecimal getValeurStock() {
            return valeurStock;
        }

        public LocalDate getDateDernierAppro() {
            return dateDernierAppro;
        }

        // Getter formaté pour la date du dernier appro
        public String getDateDernierApproFormat() {
            if (dateDernierAppro == null)
                return "-";
            return dateDernierAppro.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
    }

    public static class CommandeDetails {
        private long idCommande;
        private long idProduit;
        private String libelleProduit;
        private int quantite;
        private BigDecimal prixUnitaire;
        private BigDecimal coutTotal;

        // Constructeur, Getters et Setters
        public CommandeDetails(long idCommande, long idProduit, String libelleProduit, int quantite,
                BigDecimal prixUnitaire, BigDecimal coutTotal) {
            this.idCommande = idCommande;
            this.idProduit = idProduit;
            this.libelleProduit = libelleProduit;
            this.quantite = quantite;
            this.prixUnitaire = prixUnitaire;
            this.coutTotal = coutTotal;
        }

        public String getLibelleProduit() {
            return libelleProduit;
        }

        public long getIdCommande() {
            return idCommande;
        }

        public long getIdProduit() {
            return idProduit;
        }

        public int getQuantite() {
            return quantite;
        }

        public BigDecimal getPrixUnitaire() {
            return prixUnitaire;
        }

        public BigDecimal getCoutTotal() {
            return coutTotal;
        }

        @Override
        public String toString() {
            return "Produit: " + libelleProduit + " | Quantité: " + quantite + " | P.U: " + prixUnitaire + " | Total: "
                    + coutTotal;
        }
    }

    public static class InfoEncaissement {
        private final LongProperty idVente;
        private final StringProperty dateVente;
        private final StringProperty heureVente;
        private final StringProperty commandeClient;
        private final ObjectProperty<BigDecimal> montantTotal;
        private final StringProperty statutTransaction;

        public InfoEncaissement(long idVente, String dateVente, String heureVente,
                String commandeClient, BigDecimal montantTotal, String statutTransaction) {
            this.idVente = new SimpleLongProperty(idVente);
            this.dateVente = new SimpleStringProperty(dateVente);
            this.heureVente = new SimpleStringProperty(heureVente);
            this.commandeClient = new SimpleStringProperty(commandeClient);
            this.montantTotal = new SimpleObjectProperty<>(montantTotal);
            this.statutTransaction = new SimpleStringProperty(statutTransaction);
        }

        // Getters pour JavaFX Property
        public LongProperty idVenteProperty() {
            return idVente;
        }

        public StringProperty dateVenteProperty() {
            return dateVente;
        }

        public StringProperty heureVenteProperty() {
            return heureVente;
        }

        public StringProperty commandeClientProperty() {
            return commandeClient;
        }

        public ObjectProperty<BigDecimal> montantTotalProperty() {
            return montantTotal;
        }

        public StringProperty statutTransactionProperty() {
            return statutTransaction;
        }

        // Getters classiques
        public long getIdVente() {
            return idVente.get();
        }

        public String getDateVente() {
            return dateVente.get();
        }

        public String getHeureVente() {
            return heureVente.get();
        }

        public String getCommandeClient() {
            return commandeClient.get();
        }

        public BigDecimal getMontantTotal() {
            return montantTotal.get();
        }

        public String getStatutTransaction() {
            return statutTransaction.get();
        }
    }

    public static class TableauBilanJournalier {
        private LocalDate date;
        private BigDecimal chiffreAffaires;

        public TableauBilanJournalier(LocalDate date, BigDecimal chiffreAffaires) {
            this.date = date;
            this.chiffreAffaires = chiffreAffaires;
        }

        public LocalDate getDate() {
            return date;
        }

        public void setDate(LocalDate date) {
            this.date = date;
        }

        public BigDecimal getChiffreAffaires() {
            return chiffreAffaires;
        }

        public void setChiffreAffaires(BigDecimal chiffreAffaires) {
            this.chiffreAffaires = chiffreAffaires;
        }
    }

    public static class TableauBilanMensuel {
        private String mois;
        private BigDecimal chiffreAffaires;

        public TableauBilanMensuel(String mois, BigDecimal chiffreAffaires) {
            this.mois = mois;
            this.chiffreAffaires = chiffreAffaires;
        }

        public String getMois() {
            return mois;
        }

        public void setMois(String mois) {
            this.mois = mois;
        }

        public BigDecimal getChiffreAffaires() {
            return chiffreAffaires;
        }

        public void setChiffreAffaires(BigDecimal chiffreAffaires) {
            this.chiffreAffaires = chiffreAffaires;
        }
    }

    public static class TableauBilanAnnuel {
        private int annee;
        private BigDecimal chiffreAffaires;

        public TableauBilanAnnuel(int annee, BigDecimal chiffreAffaires) {
            this.annee = annee;
            this.chiffreAffaires = chiffreAffaires;
        }

        public int getAnnee() {
            return annee;
        }

        public void setAnnee(int annee) {
            this.annee = annee;
        }

        public BigDecimal getChiffreAffaires() {
            return chiffreAffaires;
        }

        public void setChiffreAffaires(BigDecimal chiffreAffaires) {
            this.chiffreAffaires = chiffreAffaires;
        }
    }

    public static class InfoPDFBilanJournalier {
        private String libelleBilan;
        private String nomProduit;
        private int quantiteDepart;
        private int quantiteConsomme;
        private int quantiteRestante;
        private BigDecimal prixUnitaire;

        // Constructeur par défaut
        public InfoPDFBilanJournalier() {
        }

        // Constructeur avec tous les paramètres
        public InfoPDFBilanJournalier(String libelleBilan, String nomProduit, int quantiteDepart, int quantiteConsomme,
                int quantiteRestante, BigDecimal prixUnitaire) {
            this.libelleBilan = libelleBilan;
            this.nomProduit = nomProduit;
            this.quantiteDepart = quantiteDepart;
            this.quantiteConsomme = quantiteConsomme;
            this.quantiteRestante = quantiteRestante;
            this.prixUnitaire = prixUnitaire;
        }

        // Getters et Setters
        public String getLibelleBilan() {
            return libelleBilan;
        }

        public void setLibelleBilan(String libelleBilan) {
            this.libelleBilan = libelleBilan;
        }

        public String getNomProduit() {
            return nomProduit;
        }

        public int getQuantiteDepart() {
            return quantiteDepart;
        }

        public int getQuantiteConsomme() {
            return quantiteConsomme;
        }

        public int getQuantiteRestante() {
            return quantiteRestante;
        }

        public BigDecimal getPrixUnitaire() {
            return prixUnitaire;
        }

        public BigDecimal getPrixTotal() {
            if (prixUnitaire == null) {
                return BigDecimal.ZERO;
            }
            return prixUnitaire.multiply(BigDecimal.valueOf(quantiteConsomme));
        }
    }

    public static class TotauxEncaissement {
        private final BigDecimal totalEspeces;
        private final BigDecimal totalMobileMoney;
        private final BigDecimal totalGeneral;

        public TotauxEncaissement(BigDecimal totalEspeces, BigDecimal totalMobileMoney, BigDecimal totalGeneral) {
            this.totalEspeces = totalEspeces != null ? totalEspeces : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.totalMobileMoney = totalMobileMoney != null ? totalMobileMoney
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.totalGeneral = totalGeneral != null ? totalGeneral : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        public BigDecimal getTotalEspeces() {
            return totalEspeces;
        }

        public BigDecimal getTotalMobileMoney() {
            return totalMobileMoney;
        }

        public BigDecimal getTotalGeneral() {
            return totalGeneral;
        }
    }

    public static class InfoPDFBilanMensuel {
        private String nomProduit;
        private int quantiteDepart;
        private int quantiteConsomme;
        private int quantiteRestante;
        private BigDecimal prixUnitaire;

        // Constructeur par défaut
        public InfoPDFBilanMensuel() {
        }

        // Constructeur avec tous les paramètres
        public InfoPDFBilanMensuel(String nomProduit, int quantiteDepart, int quantiteConsomme,
                int quantiteRestante, BigDecimal prixUnitaire) {
            this.nomProduit = nomProduit;
            this.quantiteDepart = quantiteDepart;
            this.quantiteConsomme = quantiteConsomme;
            this.quantiteRestante = quantiteRestante;
            this.prixUnitaire = prixUnitaire;

        }

        // Getters et Setters
        public String getNomProduit() {
            return nomProduit;
        }

        public int getQuantiteDepart() {
            return quantiteDepart;
        }

        public int getQuantiteConsomme() {
            return quantiteConsomme;
        }

        public int getQuantiteRestante() {
            return quantiteRestante;
        }

        public BigDecimal getPrixUnitaire() {
            return prixUnitaire;
        }

        public BigDecimal getPrixTotal() {
            if (prixUnitaire == null) {
                return BigDecimal.ZERO;
            }
            // Multiplication correcte avec BigDecimal
            return prixUnitaire.multiply(BigDecimal.valueOf(quantiteConsomme));
        }

    }

    public static class InfoPDFBilanAnnuel {

        private String nomProduit;
        private int quantiteDepart;
        private int quantiteConsomme;
        private int quantiteRestante;
        private BigDecimal prixUnitaire;

        // Constructeur par défaut
        public InfoPDFBilanAnnuel() {
        }

        // Constructeur avec tous les paramètres
        public InfoPDFBilanAnnuel(String nomProduit, int quantiteDepart, int quantiteConsomme,
                int quantiteRestante, BigDecimal prixUnitaire) {
            this.nomProduit = nomProduit;
            this.quantiteDepart = quantiteDepart;
            this.quantiteConsomme = quantiteConsomme;
            this.quantiteRestante = quantiteRestante;
            this.prixUnitaire = prixUnitaire;
        }

        // Getters et Setters
        public String getNomProduit() {
            return nomProduit;
        }

        public int getQuantiteDepart() {
            return quantiteDepart;
        }

        public int getQuantiteConsomme() {
            return quantiteConsomme;
        }

        public int getQuantiteRestante() {
            return quantiteRestante;
        }

        public BigDecimal getPrixUnitaire() {
            return prixUnitaire;
        }

        public BigDecimal getPrixTotal() {
            if (prixUnitaire == null) {
                return BigDecimal.ZERO;
            }
            // Multiplication correcte avec BigDecimal
            return prixUnitaire.multiply(BigDecimal.valueOf(quantiteConsomme));
        }

    }

    public static class AlerteLot {

        private final long idProduit;
        private final long idStock;
        private final String nomProduit;
        private final int numeroLot;
        private final String dateApprov;
        private final String dateExp;
        private final int joursRestants;

        public AlerteLot(long idProduit, long idStock, String nomProduit, int numeroLot,
                String dateApprov, String dateExp, int joursRestants) {
            this.idProduit = idProduit;
            this.idStock = idStock;
            this.nomProduit = nomProduit;
            this.numeroLot = numeroLot;
            this.dateApprov = dateApprov;
            this.dateExp = dateExp;
            this.joursRestants = joursRestants;
        }

        public long getIdProduit() {
            return idProduit;
        }

        public long getIdStock() {
            return idStock;
        }

        public String getNomProduit() {
            return nomProduit;
        }

        public int getNumeroLot() {
            return numeroLot;
        }

        public String getDateApprov() {
            return dateApprov;
        }

        public String getDateExp() {
            return dateExp;
        }

        public int getJoursRestants() {
            return joursRestants;
        }
    }

    public static class DetailBilanMensuelProduit {
        private final Long idProduit;
        private final String nomProduit;
        private final int totalVendu;
        private final BigDecimal prixUnitaire;
        private final BigDecimal prixTotal;

        public DetailBilanMensuelProduit(Long idProduit, String nomProduit, int totalVendu,
                BigDecimal prixUnitaire, BigDecimal prixTotal) {
            this.idProduit = idProduit;
            this.nomProduit = nomProduit;
            this.totalVendu = totalVendu;
            this.prixUnitaire = prixUnitaire;
            this.prixTotal = prixTotal;
        }

        public Long getIdProduit() {
            return idProduit;
        }

        public String getNomProduit() {
            return nomProduit;
        }

        public int getTotalVendu() {
            return totalVendu;
        }

        public BigDecimal getPrixUnitaire() {
            return prixUnitaire;
        }

        public BigDecimal getPrixTotal() {
            return prixTotal;
        }
    }

    public static class LigneVenteJournalier {
        private final long idVente;
        private final String numeroRecu;
        private final String identifiantBinome;
        private final String heureVente;
        private final String typeEncaissement;
        private final BigDecimal montantTotal;
        private final String statutVente;

        public LigneVenteJournalier(long idVente, String numeroRecu, String identifiantBinome,
                String heureVente, String typeEncaissement, BigDecimal montantTotal, String statutVente) {
            this.idVente = idVente;
            this.numeroRecu = numeroRecu != null ? numeroRecu : "-";
            this.identifiantBinome = identifiantBinome != null ? identifiantBinome : "-/-";
            this.heureVente = heureVente != null ? heureVente : "";
            this.typeEncaissement = typeEncaissement != null ? typeEncaissement : "-";
            this.montantTotal = montantTotal != null ? montantTotal : BigDecimal.ZERO;
            this.statutVente = statutVente != null ? statutVente : "-";
        }

        public long getIdVente() {
            return idVente;
        }

        public String getNumeroRecu() {
            return numeroRecu;
        }

        public String getIdentifiantBinome() {
            return identifiantBinome;
        }

        public String getHeureVente() {
            return heureVente;
        }

        public String getTypeEncaissement() {
            return typeEncaissement;
        }

        public BigDecimal getMontantTotal() {
            return montantTotal;
        }

        public String getStatutVente() {
            return statutVente;
        }
    }

    public static class LigneDetailPanier {
        private final String nomProduit;
        private final int quantite;
        private final BigDecimal prixUnitaire;
        private final BigDecimal montantTotal;

        public LigneDetailPanier(String nomProduit, int quantite, BigDecimal prixUnitaire, BigDecimal montantTotal) {
            this.nomProduit = nomProduit != null ? nomProduit : "-";
            this.quantite = quantite;
            this.prixUnitaire = prixUnitaire != null ? prixUnitaire : BigDecimal.ZERO;
            this.montantTotal = montantTotal != null ? montantTotal : BigDecimal.ZERO;
        }

        public String getNomProduit() {
            return nomProduit;
        }

        public int getQuantite() {
            return quantite;
        }

        public BigDecimal getPrixUnitaire() {
            return prixUnitaire;
        }

        public BigDecimal getMontantTotal() {
            return montantTotal;
        }
    }

    public record SyntheseAnnuelle(
            long nbTickets,
            BigDecimal caBrut,
            BigDecimal totalRemises,
            BigDecimal caNet,
            BigDecimal camvEstime,
            BigDecimal margeBruteEstimee,
            BigDecimal panierMoyen) {
    }

    public record VenteMensuelleAnnuelle(
            String mois, // Format YYYY-MM
            long nbTickets,
            BigDecimal caNet,
            BigDecimal camvEstime,
            BigDecimal margeBruteEstimee) {
    }

    public record EncaissementAnnuel(
            String modeEncaissement,
            long nbVentes,
            BigDecimal caNet) {
    }

    public record PerformanceVendeurAnnuelle(
            Integer idUtilisateur,
            String identifiant,
            String nomComplet,
            String fonction,
            long nbTickets,
            BigDecimal caNet) {
    }

    public record EtatStockAnnuel(
            String etat, // 'OK' ou 'EXP'
            long nbLots,
            long unitesRestantes,
            BigDecimal valeurStockAchat,
            BigDecimal valeurStockVente) {
    }

    public record BilanAnnuelComplet(
            int annee,
            String statutFiltre,
            SyntheseAnnuelle synthese,
            List<VenteMensuelleAnnuelle> evolutionMensuelle,
            List<EncaissementAnnuel> encaissements,
            List<PerformanceVendeurAnnuelle> performanceVendeurs,
            List<EtatStockAnnuel> etatsStock) {
    }
}
