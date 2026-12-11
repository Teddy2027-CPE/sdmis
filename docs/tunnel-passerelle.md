# Idée : tunnel IPsec entre la passerelle et le serveur

> **Statut : idée, rien n'est défini.** Ce document pose seulement le principe et les questions à se poser. Le montage sera à définir par la personne qui reprendra le sujet.

## Le principe

Aujourd'hui, la passerelle joint le backend par Internet, en HTTPS avec un jeton Keycloak (STG §3.6). Les routes de la passerelle (`/api/v1/passerelle/…`, `/ws/passerelle`) sont donc exposées publiquement, protégées seulement par le jeton.

L'idée : relier le PC passerelle au serveur par un tunnel IPsec, et ne servir les routes de la passerelle qu'à travers ce tunnel.

## Ce que ça apporterait

- Les routes de la passerelle ne seraient plus joignables depuis Internet.
- La passerelle et le serveur se reconnaîtraient mutuellement (par exemple par certificats).
- HTTPS et le jeton resteraient en place : le tunnel s'ajouterait, sans rien remplacer.

## Questions à trancher

- **Accès root sur le VPS** : le compte `cpe-projet` (Docker sans root) ne peut pas monter un tunnel IPsec ni ouvrir de port UDP public.
- **Réseau de l'école** : laisse-t-il sortir IPsec (UDP 500 et 4500) ? À tester avant de s'engager.
- **Que faire si le tunnel tombe** ? La passerelle garde déjà les trames dans son tampon, mais faut-il une route de secours ?
- **IPsec ou WireGuard** ? Les deux font l'affaire ; le choix reste ouvert.
- **Qui s'en occupe**, et pour quelle échéance.
