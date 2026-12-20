Calendrier Mensuel
==================

Widget Android affichant le calendrier du mois en cours.

Version modifiée de « Month Calendar Widget » (Tobias Kuban, www.tobiaskuban.com),
elle-même dérivée de https://github.com/romannurik/Android-MonthCalendarWidget.
Dépôt d'origine : https://github.com/alterechtschreibung/MonthCalendarWidget2FOSS

Fonctionnalités
---------------

- Semaine commençant le lundi, colonnes du samedi et du dimanche colorées.
- Boutons « mois précédent » / « mois suivant » ; un appui sur le nom du mois
  revient au mois courant.
- Retour automatique au mois courant au changement de mois.
- Icône de l'application (liste des applications) et icône « engrenage » dans
  le widget : ouvrent les paramètres (arrière-plan
  activable/désactivable avec transparence de 0 à 90 % par pas de 5 %,
  coloration des weekends activable/désactivable).
- Aucune permission, aucun accès réseau : le widget respecte votre vie privée.

Compilation
-----------

L'APK est compilé automatiquement par GitHub Actions (onglet « Actions »,
workflow « Compiler l'APK ») à chaque modification. Téléchargez l'APK dans
la section « Artifacts » de l'exécution. Android 4.1 ou plus récent.

Remarque : l'APK étant signé avec une clé de débogage propre à chaque build,
il faut désinstaller l'ancienne version avant d'installer la nouvelle.

Licences
--------

Le code source est publié sous licence Apache 2.0 (voir le fichier LICENSE) :
http://www.apache.org/licenses/LICENSE-2.0

Les icônes du lanceur (`ic_launcher`) et l'image `res/drawable-nodpi/widget_preview.png`
ont été créées à la main par Tobias Kuban (www.tobiaskuban.com). Tous droits réservés.
Vous ne pouvez pas retirer ou modifier cette mention de copyright, ni utiliser
ou modifier ces icônes sans l'accord écrit de l'auteur. Vous pouvez en
revanche les distribuer inchangées, avec cette œuvre inchangée, sans frais.

Les autres icônes (`ic_action_collapse`, `ic_action_expand`) proviennent de
http://developer.android.com/downloads/design/Android_Design_Icons_20120814.zip
Selon la notice incluse, elles peuvent être utilisées sans restriction dans
vos applications.
