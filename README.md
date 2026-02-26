# TP6 Introduction à l'IA — Prédiction des retards logistiques

Ce projet est une implémentation d'un modèle de Machine Learning en Java, appliquée à un cas d'usage de la logistique. L'objectif était de concevoir un pipeline complet , de la préparation des données jusqu'à l'entraînement, pour prédire si une livraison sera en retard à partir des caractéristiques d'une course. J'ai utilisé le framework Tribuo pour gérer tout l'écosystème ML.

## Organisation du code

J'ai structuré le projet de manière à bien séparer la donnée, le nettoyage métier et l'orchestration du modèle de Machine Learning :

- **resources** : contient le jeu de données brut (livraison_retards_dataset.csv). J'ai préféré le garder ici pour bien isoler la donnée d'entrée du code source Java.
- **HeureDepartPreprocessor** : gère le prétraitement des données avant l'ingestion par le modèle. Il lit le CSV et convertit la colonne heure_depart (format texte "HH:mm") en un format numérique décimal (heure_decimal). Sans ça, l'algorithme ne pourrait pas interpréter correctement le temps.
- **LogistiqueLMIATests (Racine)** : c'est le chef d'orchestre du projet, implémenté sous forme de tests séquentiels. Il gère la configuration des variables (features) , le chargement du CSV , le split train/test (80/20) , l'entraînement avec une régression logistique (LogisticRegressionTrainer) , l'évaluation des performances , et enfin la sérialisation du modèle appris sur le disque.
- **Difficultés rencontrées** et solutions

### 1. Le blocage de Maven et les dépendances
Le TP nécessitait l'import de Tribuo et Mockito, mais Maven n'arrivait pas à comprendre qu'il devait se recharger et bloquait tout (erreurs de lock, dépendances introuvables).
Solution : nettoyage strict du pom.xml. J'ai restructuré les balises <properties> et <dependencies> à l'intérieur d'une racine <project> valide, et j'ai surtout dû enlever la plupart des balises <scope> (comme le scope test) pour forcer le téléchargement des librairies, rétablir la situation et pouvoir enfin coder.

### 2. L'encodage des variables catégorielles avec Tribuo
Le dataset simule des données réelles et contient beaucoup de texte (jour de la semaine, type de véhicule, présence de pluie en "oui/non") . Le problème, c'est qu'un modèle mathématique de régression logistique ne comprend que des nombres.
Solution : l'utilisation des FieldProcessor de Tribuo. Plutôt que de coder un mapping manuel laborieux, j'ai assigné des DoubleFieldProcessor aux valeurs numériques (distance, heure) et j'ai laissé Tribuo gérer l'encodage automatique des textes via des IdentityProcessor. Le framework s'occupe de la vectorisation sous le capot.

### 3. Garantir l'ordre d'exécution du pipeline ML
Dans un pipeline de Machine Learning, l'ordre est strict : on ne peut pas évaluer un modèle avant de l'avoir entraîné, ni l'entraîner avant d'avoir splitté les données. Si on utilise JUnit de base, l'ordre d'exécution des méthodes de test n'est pas garanti et ça explose.
Solution : l'utilisation de l'annotation @TestMethodOrder(MethodOrderer.OrderAnnotation.class). J'ai placé des @Order(1), @Order(2), etc., sur chaque étape. Cela permet d'exécuter tout le workflow de A à Z (du chargement du CSV jusqu'au predict()) de manière 100% prédictible, tout en gardant un code découpé, propre et testable méthode par méthode.
