**Documentation - Mobile UQAC**

**IMPORTANT**

*A ajouter aux local properties :* 

SUPABASE_URL=https://nsmacbqvvimenygitoyt.supabase.co/
SUPABASE_PUBLISHABLE_KEY=sb_publishable_Q4GBAQz7aKd5R0UOKoexwA_hGh7uvRM 


**Idée de base**

L’idée initiale du projet était de développer une application de géofencing dédiée à la randonnée, permettant aux utilisateurs de créer des zones d’intérêt et de suivre des itinéraires pour s’y rendre.

Nous avons finalement choisi de réduire le périmètre du projet afin de nous concentrer sur les fonctionnalités de localisation et de géofencing. Dans notre application, chaque utilisateur peut créer des zones d’intérêt que les autres utilisateurs peuvent consulter directement sur la carte en cliquant dessus. Ils peuvent également recevoir des notifications lorsqu’ils pénètrent dans une nouvelle zone d’intérêt.

**Affichage des zones sur la carte :**

La carte est affichée avec MapLibre (style OpenFreeMap « Liberty », caméra initiale sur Montréal). Le MapView est créé par rememberMapView dans MapViewHelpers, qui gère aussi son cycle de vie, et MapScreen reçoit la carte et son style de façon asynchrone. Il est en mode texture (textureMode) pour pouvoir s’animer avec le reste de l’interface Compose pendant les changements d’écran.

Chaque zone est un cercle dont le rayon est en mètres. Un calque de cercle de MapLibre est dimensionné en pixels, donc on dessine plutôt un polygone : circlePolygon (ZoneGeometry) calcule 64 points à partir du centre, du rayon et du rayon de la Terre (6 371 008,8 m).

- Deux sources GeoJSON : « zones » (un polygone par zone) et « zone-centers » (un point par zone, qui porte l’icône)
- Deux calques : zones-fill (FillLayer) pour le remplissage et zones-icons (SymbolLayer) pour l’icône au centre
- Chaque élément porte les propriétés id, type et visited. visited vaut 1 ou 0, car MapLibre gère mal les booléens dans les expressions

*Apparence selon l’état de la zone :*

ZoneLayers.update choisit l’apparence avec des expressions MapLibre, à partir de visited et de type :

- Zone découverte : couleur du type (zoneTypeStyles, avec une couleur par défaut pour un type inconnu), remplissage à 0.4 d’opacité, icône pleine
- Zone pas encore découverte : gris (#9ca3af), remplissage à 0.25 d’opacité, icône à 0.5 d’opacité
- L’icône vient d’une image par type (createZoneIcon), nommée « zone-icon- » suivi du type

ZoneLayers.update est relancé à chaque changement de style, de zones ou de visites (visitedIds dans MapViewModel). À la première exécution, il ajoute les icônes, les sources et les calques. Ensuite, il met seulement les données à jour avec setGeoJson.

*Position de l’utilisateur et clic sur une zone :*

- Point bleu : showUserLocation (UserLocation) active le LocationComponent une fois la permission accordée, avec suivi de la caméra à un zoom de 15. Le cercle de précision est masqué
- Clic : ZoneClickEffect (MapScreen) écoute les clics sur la carte. zoneIdAt interroge les calques d’icônes et de cercles avec queryRenderedFeatures, donc les deux sont cliquables. L’id est envoyé à AppNavHost, qui ouvre ZoneDetailsScreen. Si rien n’est touché, la carte réagit normalement
- Rechargement : MapScreen demande les zones et les visites à MapViewModel en arrivant, puis toutes les 30 secondes. Les visites chargées sont fusionnées avec celles reçues en direct, pour ne rien écraser

*Création d’une zone depuis la carte :*

- Le bouton « + » appelle createZoneTarget (UserLocation) : position GPS de l’utilisateur, ou centre de la carte s’il n’y en a pas. AppNavHost ouvre alors CreateZoneScreen avec Routes.createZone(lat, lng)
- CreateZoneScreen affiche un aperçu de la carte (ZoneMapPreview) avec le cercle de la zone, dont la couleur suit le type choisi, un curseur de rayon (minimum, maximum et pas définis dans CreateZoneViewModel), le type, le nom, la description et les photos
- Le bouton « Publier » reste désactivé tant que le nom et la description sont vides. Il lit les photos (readPhoto) et lance la création décrite dans la section Base de données (photos dans Storage, puis zone, puis visite du créateur)
- Après la publication, on revient à la carte avec popBackStack. Elle recharge les zones et la nouvelle zone apparaît déjà découverte, puisque son créateur l’a visitée à la création

*Ce qui se passe quand on entre dans une zone :*

- Permissions : rememberLocationPermission (MapPermissions) demande dans l’ordre la localisation précise, les notifications, puis la localisation en arrière-plan. Sur Android 11 et plus, cette dernière ouvre les réglages de l’application, où il faut choisir « Toujours autoriser ». Sans elle, la détection ne marche que application ouverte
- Enregistrement : GeofenceManager.register transforme chaque zone en geofence circulaire de Google Play Services, avec le même centre et le même rayon (100 m minimum, 100 zones maximum, déclenchement à l’entrée seulement). Une signature des zones, gardée dans les SharedPreferences, évite de tout réenregistrer quand rien n’a changé. L’appel vient de MapScreen quand les zones changent, et de GeofenceSyncWorker (au lancement de l’application via GeoFencingApp, toutes les 6 heures, et après un redémarrage du téléphone grâce à BootReceiver)
- Détection : à l’entrée dans le cercle, Android appelle GeofenceReceiver, même si l’application est fermée. Le receiver ne fait aucun appel réseau
- Notification : GeofenceNotifier affiche tout de suite « Zone à proximité » avec le nom de la zone, une seule fois par zone. Un cache local (visited_local) évite les doublons et marche hors ligne. Toucher la notification ouvre l’application
- Enregistrement de la visite : le receiver planifie un MarkVisitedWorker pour la zone. Il attend une connexion réseau et une session ouverte, insère la ligne dans zone_visits via SupabaseVisitRepository, et réessaie avec un délai croissant en cas d’échec
- Mise à jour de la carte : markVisited envoie l’id de la zone dans VisitEvents. MapViewModel l’ajoute à visitedIds et la zone passe du gris à sa couleur. Si la carte n’est pas ouverte, elle récupère les visites au prochain chargement
- Détails : en cliquant sur une zone, découverte ou non, l'utilisateur ouvre ZoneDetailsScreen. ZoneDetailsViewModel charge la zone depuis Supabase avec son id et vérifie si elle figure dans les visites de l'utilisateur. ZoneDetailsContent affiche les photos (carrousel), le type, le nom, la description, les coordonnées et le rayon, avec un badge qui indique si la zone a été découverte.

**Base de données**

Notre application utilise Supabase comme système de gestion de base de données. Le choix s’est principalement fait pour pouvoir y stocker les photos des utilisateurs.

*Dans Supabase on gère plusieurs choses :*

- Authentification : gérée en grande partie par Supabase (id, email, mdp, prénom)
- Toutes les zones géographiques créés dans l'application : “zones” (id, name, description, type, latitude, longitude, radius, photos, created_by)
- Quelles zones ont été visitées par chaque utilisateur : “zones_visits” (user_id, zone_id)
- Le stockage des urls des photos pour éviter de stocker des fichiers volumineux directement dans la base de données : “photo” (photo/userId/zoneId/a.jpg)

*C’est utilisé concrètement de cette manière dans la création d’une zone :* 

1. L’utilisateur remplit le formulaire (nom, description, type, GPS, rayon)
2. Les photos sont préparées (PhotoData avec données de l’image et son format)
3. Création de son id
4. Envoi des photos (Supabase Storage)
5. Enregistrement de la zone (table zones)
6. Enregistrement de la visite de l’user qui vient de la créer (table zone_visits)

*Mise à jour de la carte :* 

Utilisation d’un objet VisitEvents, qui, lorsqu’une visite est enregistrée, renvoie l’id de la zone 
La carte l’écoute pour se mettre à jour sans avoir à recharger toutes les données depuis Supabase

*Récupération des données :* 

On utilise des Repository pour centraliser les communications avec Supabase et permettre de potentiellement changer de base de données plus tard.

*On a ces 3 Repository :* 
- SupabaseAuthRepository : connexion, inscription et déconnexion
- SupabaseZoneRepository : création et récupération des zones
- SupabaseVisitRepository : enregistrement et récupération des visites

Les données récupérées sont très souvent converties en objets Kotlin (ZoneData, VisitData) pour faciliter leur utilisation dans l’application.

**Gestion de l’interface** 

Dans notre projet, l’interface est développée avec Jetpack Compose. 

Nous avons organisé notre code pour séparer les différentes éléments de l'interface et éviter de surcharger les fichiers : 

- Screens : écrans complets de l’application
- Items : composant visuels réutilisables
- ViewModels : gèrent les données et la logique des écrans
- Strings.xml : centralisent les textes affichés dans l’app

**Navigation**

La navigation de l’app est gérée à l’aide de Jetpack Navigation Compose.

*1. AppRoot : point d'entrée de l’interface et gestion de la navigation globale*

Celui-ci récupère l’état d'authentification depuis AppViewModel afin de déterminer quel écran afficher au démarrage.

Il y a 3 situations possibles : 
- Chargement : indicateur de progression
- Utilisateur connecté : l’application démarre directement sur la carte
- Utilisateur non connecté : l’application démarre directement sur l’écran d’accueil

*2. AppNavHost : définition des différents écrans et de leurs destinations*

Chaque route est associée à un écran et peut recevoir des callbacks, ce qui permet à l’écran de déclencher une navigation sans gérer directement le NavController. Cette organisation permet de séparer la logique d’affichage des écrans de la logique de navigation.

*3. Routes : centralisation des routes utilisées dans l’app*

L’objet Routes centralise les noms de destinations sous forme de constantes, ce qui évite les potentielles erreurs si on avait utilisé à la place directement des chaînes de caractères. 

Certaines destinations utilisent des paramètres dynamiques, comme par exemple la création d’une zone qui nécessite les coordonnées GPS de l’emplacement. 

Les paramètres de latitude et de longitude sont ensuite récupérés dans AppNavHost via navArgument() pour être transmis à CreateZoneScreen.

*Gestion de l'authentification et des retours :*

La navigation prend également en compte l’état de connexion de l’utilisateur.

La fonction navigateToMainGraph() est appelée après une connexion ou une inscription réussie. Elle redirige l’utilisateur vers la carte et supprime l’écran d’accueil ainsi que l’historique d’authentification de la pile de navigation.

Ainsi, l’utilisateur ne peut pas revenir aux écrans de connexion ou d’inscription avec le bouton retour après s’être authentifié.

À l’inverse, dans AppRoot, un LaunchedEffect surveille les changements de l’état d’authentification. Si l’utilisateur devient non authentifié alors qu’il se trouve sur un onglet principal, il est automatiquement redirigé vers l’écran d’accueil. L’ancienne pile de navigation est alors supprimée.
 






