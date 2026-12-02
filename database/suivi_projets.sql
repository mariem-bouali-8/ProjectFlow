-- ProjectFlow : base de données (script de l'Étudiant 1)
-- Exécuter tout le script dans MySQL Workbench (éclair).
CREATE DATABASE IF NOT EXISTS suivi_projets CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE suivi_projets;

-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: suivi_projets
-- ------------------------------------------------------
-- Server version	5.5.5-10.4.32-MariaDB

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `affecter`
--

DROP TABLE IF EXISTS `affecter`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `affecter` (
  `id_tache` int(11) NOT NULL,
  `id_utilisateur` int(11) NOT NULL,
  PRIMARY KEY (`id_tache`,`id_utilisateur`),
  KEY `fk_affecter_utilisateur` (`id_utilisateur`),
  CONSTRAINT `fk_affecter_tache` FOREIGN KEY (`id_tache`) REFERENCES `tache` (`id_tache`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_affecter_utilisateur` FOREIGN KEY (`id_utilisateur`) REFERENCES `utilisateur` (`id_utilisateur`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `affecter`
--

LOCK TABLES `affecter` WRITE;
/*!40000 ALTER TABLE `affecter` DISABLE KEYS */;
INSERT INTO `affecter` VALUES (1,2),(2,2),(2,3),(3,3),(4,2),(5,2),(5,3),(6,2),(7,1),(8,1),(8,3);
/*!40000 ALTER TABLE `affecter` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `jalon`
--

DROP TABLE IF EXISTS `jalon`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `jalon` (
  `id_jalon` int(11) NOT NULL AUTO_INCREMENT,
  `titre` varchar(150) NOT NULL,
  `description` text DEFAULT NULL,
  `date_echeance` date NOT NULL,
  `id_projet` int(11) NOT NULL,
  PRIMARY KEY (`id_jalon`),
  KEY `fk_jalon_projet` (`id_projet`),
  CONSTRAINT `fk_jalon_projet` FOREIGN KEY (`id_projet`) REFERENCES `projet` (`id_projet`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `jalon`
--

LOCK TABLES `jalon` WRITE;
/*!40000 ALTER TABLE `jalon` DISABLE KEYS */;
INSERT INTO `jalon` VALUES (1,'Conception & Base de données','UML, MLD et script SQL','2026-11-15',1),(2,'Développement Back-end & Front-end','Code de l\'application','2026-12-05',1),(3,'Tests & Rapport final','Validation et documentation','2026-12-15',1),(4,'Maquettes et prototype','Écrans de l\'application mobile','2026-12-20',2);
/*!40000 ALTER TABLE `jalon` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `livrable`
--

DROP TABLE IF EXISTS `livrable`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `livrable` (
  `id_livrable` int(11) NOT NULL AUTO_INCREMENT,
  `nom` varchar(150) NOT NULL,
  `chemin_fichier` varchar(255) NOT NULL,
  `date_depot` date NOT NULL,
  `statut` enum('EN_ATTENTE','VALIDE','REJETE') NOT NULL DEFAULT 'EN_ATTENTE',
  `motif_rejet` varchar(255) DEFAULT NULL,
  `id_jalon` int(11) NOT NULL,
  `id_utilisateur` int(11) NOT NULL,
  PRIMARY KEY (`id_livrable`),
  KEY `fk_livrable_utilisateur` (`id_utilisateur`),
  KEY `idx_livrable_jalon` (`id_jalon`),
  CONSTRAINT `fk_livrable_jalon` FOREIGN KEY (`id_jalon`) REFERENCES `jalon` (`id_jalon`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_livrable_utilisateur` FOREIGN KEY (`id_utilisateur`) REFERENCES `utilisateur` (`id_utilisateur`) ON UPDATE CASCADE,
  CONSTRAINT `ck_livrable_motif` CHECK (`statut` <> 'REJETE' or `motif_rejet` is not null and `motif_rejet` <> '')
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `livrable`
--

LOCK TABLES `livrable` WRITE;
/*!40000 ALTER TABLE `livrable` DISABLE KEYS */;
INSERT INTO `livrable` VALUES (1,'Script_BDD_et_MLD.zip','livrables/jalon1/Script_BDD_et_MLD.zip','2026-11-14','EN_ATTENTE',NULL,1,3),(2,'Diagramme_UML.pdf','livrables/jalon1/Diagramme_UML.pdf','2026-11-11','REJETE','Cardinalités à corriger',1,2);
/*!40000 ALTER TABLE `livrable` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `participer`
-- (membres d'un projet : un utilisateur rejoint un projet avec son code d'invitation ;
--  le chef du projet est projet.id_utilisateur, il n'est pas dans cette table)
--

DROP TABLE IF EXISTS `participer`;
CREATE TABLE `participer` (
  `id_projet` int(11) NOT NULL,
  `id_utilisateur` int(11) NOT NULL,
  `date_adhesion` date NOT NULL,
  PRIMARY KEY (`id_projet`,`id_utilisateur`),
  KEY `fk_participer_utilisateur` (`id_utilisateur`),
  CONSTRAINT `fk_participer_projet` FOREIGN KEY (`id_projet`) REFERENCES `projet` (`id_projet`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_participer_utilisateur` FOREIGN KEY (`id_utilisateur`) REFERENCES `utilisateur` (`id_utilisateur`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

LOCK TABLES `participer` WRITE;
INSERT INTO `participer` VALUES (1,2,'2026-11-01'),(1,3,'2026-11-01'),(2,1,'2026-11-20'),(2,3,'2026-11-20');
UNLOCK TABLES;

--
-- Table structure for table `projet`
--

DROP TABLE IF EXISTS `projet`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `projet` (
  `id_projet` int(11) NOT NULL AUTO_INCREMENT,
  `titre` varchar(150) NOT NULL,
  `description` text DEFAULT NULL,
  `date_debut` date NOT NULL,
  `date_fin` date NOT NULL,
  `id_utilisateur` int(11) NOT NULL COMMENT 'chef du projet',
  `code_invitation` varchar(12) NOT NULL COMMENT 'code envoyé aux membres pour rejoindre le projet',
  PRIMARY KEY (`id_projet`),
  UNIQUE KEY `uq_projet_code` (`code_invitation`),
  KEY `fk_projet_utilisateur` (`id_utilisateur`),
  CONSTRAINT `fk_projet_utilisateur` FOREIGN KEY (`id_utilisateur`) REFERENCES `utilisateur` (`id_utilisateur`) ON UPDATE CASCADE,
  CONSTRAINT `ck_projet_dates` CHECK (`date_fin` >= `date_debut`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `projet`
--

LOCK TABLES `projet` WRITE;
/*!40000 ALTER TABLE `projet` DISABLE KEYS */;
INSERT INTO `projet` VALUES (1,'Application Web E-Commerce','Développement d\'une boutique en ligne : conception, base de données, back-end, front-end, tests.','2026-11-01','2026-12-15',1,'PF-4QH9TZ'),(2,'Application mobile de covoiturage','Application de covoiturage entre étudiants : maquettes, prototype et tests.','2026-11-20','2027-01-31',2,'PF-K7M2XQ');
/*!40000 ALTER TABLE `projet` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tache`
--

DROP TABLE IF EXISTS `tache`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tache` (
  `id_tache` int(11) NOT NULL AUTO_INCREMENT,
  `titre` varchar(150) NOT NULL,
  `description` text DEFAULT NULL,
  `poids` int(11) NOT NULL DEFAULT 1,
  `priorite` enum('HAUTE','MOYENNE','BASSE') NOT NULL DEFAULT 'MOYENNE',
  `statut` enum('A_FAIRE','EN_COURS','TERMINEE') NOT NULL DEFAULT 'A_FAIRE',
  `date_echeance` date NOT NULL,
  `id_jalon` int(11) NOT NULL,
  PRIMARY KEY (`id_tache`),
  KEY `idx_tache_statut` (`statut`),
  KEY `idx_tache_priorite` (`priorite`),
  KEY `idx_tache_jalon` (`id_jalon`),
  CONSTRAINT `fk_tache_jalon` FOREIGN KEY (`id_jalon`) REFERENCES `jalon` (`id_jalon`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `ck_tache_poids` CHECK (`poids` > 0)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tache`
--

LOCK TABLES `tache` WRITE;
/*!40000 ALTER TABLE `tache` DISABLE KEYS */;
INSERT INTO `tache` VALUES (1,'Modéliser le diagramme de classes UML','Classes, associations, cardinalités',2,'HAUTE','TERMINEE','2026-11-10',1),(2,'Écrire le script SQL et insérer les données','Tables, contraintes, jeu de test',3,'HAUTE','EN_COURS','2026-11-14',1),(3,'Développer le back-end (DAO et services)','JDBC, règles métier',5,'HAUTE','A_FAIRE','2026-12-01',2),(4,'Développer le front-end (IHM)','Écrans, recherche et filtres',4,'MOYENNE','A_FAIRE','2026-12-05',2),(5,'Tester l\'application','Scénarios et correction de bugs',3,'MOYENNE','A_FAIRE','2026-12-12',3),(6,'Rédiger le rapport final','Rapport PDF de 10 à 15 pages',2,'BASSE','A_FAIRE','2026-12-15',3),(7,'Réaliser les maquettes des écrans','Accueil, recherche de trajet, réservation',3,'HAUTE','EN_COURS','2026-12-10',4),(8,'Tester le prototype','Parcours de réservation',2,'MOYENNE','A_FAIRE','2026-12-18',4);
/*!40000 ALTER TABLE `tache` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `utilisateur`
--

DROP TABLE IF EXISTS `utilisateur`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `utilisateur` (
  `id_utilisateur` int(11) NOT NULL AUTO_INCREMENT,
  `nom` varchar(50) NOT NULL,
  `prenom` varchar(50) NOT NULL,
  `email` varchar(100) NOT NULL,
  `mot_de_passe` varchar(255) NOT NULL,
  PRIMARY KEY (`id_utilisateur`),
  UNIQUE KEY `uq_utilisateur_email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `utilisateur`
--

LOCK TABLES `utilisateur` WRITE;
/*!40000 ALTER TABLE `utilisateur` DISABLE KEYS */;
INSERT INTO `utilisateur` VALUES (1,'Gharbi','Mohamed','chef@isitcom.tn','fa0990ab6f2ecfd562611cedad67152e8c1117f91c22d15094d1e242314243af'),(2,'Sara','Sara','sara@isitcom.tn','926b4b8a00cfab44b758450fa6bf188d4bf8541c2fd6b3d9b93d152d43a99f64'),(3,'Youssef','Youssef','youssef@isitcom.tn','5312f12a54966726410450a6f72430f338be559f4e8ec32745a911ec28c29e74');
/*!40000 ALTER TABLE `utilisateur` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-29 20:03:05
