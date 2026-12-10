# Applications mobiles

Un seul projet Gradle Kotlin Multiplatform pour les deux applications Android :

- **App Pompier** : reçoit les alertes (notifications Firebase), accepte ou refuse, suit la mission. Communique avec le backend en HTTPS sur la 4G.
- **App Terrain** : embarquée dans le véhicule, envoie position, télémétrie et statut **par radio** via le micro:bit.

Le code commun (modèles, codec des trames en Kotlin) est partagé entre les deux.
