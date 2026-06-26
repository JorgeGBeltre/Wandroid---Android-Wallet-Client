// --- INSTRUCCIONES PARA CONFIGURAR FIREBASE ---
//
// PASO 1: Crear un proyecto Firebase
//   1. Ve a https://console.firebase.google.com/
//   2. Crea un nuevo proyecto o usa uno existente
//   3. Agrega una app de Android con el Package Name: "com.wallet.wandroid"
//   4. Descarga el archivo "google-services.json" y colócalo en: src/Wandroid.Java/app/
//
// PASO 2: Activar Google Sign-In en Firebase
//   1. En la consola de Firebase, ve a Authentication → Sign-in method
//   2. Habilita "Google" como proveedor
//   3. Copia el "Web Client ID" que aparece allí
//   4. Pega ese ID en: app/src/main/res/values/strings.xml → web_client_id
//
// PASO 3: SHA-1 del APK de Debug
//   Para que Google Sign-In funcione en el emulador, necesitas registrar
//   el SHA-1 de tu entorno de desarrollo en la consola de Firebase.
//   Ejecuta en Android Studio:
//   > Gradle → app → signingReport
//   Copia el SHA-1 y agrégalo en Firebase Console → Configuración del proyecto → Tu app Android
//
// PASO 4: Agregar configuración de PayPal (Backend)
//   Abre: src/WalletApp.API/appsettings.json
//   Y agrega estas claves:
//
//   "PayPal": {
//     "ClientId": "TU_CLIENT_ID_DE_SANDBOX",
//     "ClientSecret": "TU_CLIENT_SECRET_DE_SANDBOX",
//     "IsSandbox": "true"
//   },
//   "Encryption": {
//     "CardKey": "TuClaveSecretaDe32Caracteres1234"
//   }
//
// PASO 5: Cómo obtener credenciales de PayPal
//   1. Ve a https://developer.paypal.com/
//   2. Crea una app en el Dashboard → Apps & Credentials → Sandbox
//   3. Copia el Client ID y Secret y pégalos en appsettings.json
//
// ===========================================================
// FIN DE INSTRUCCIONES
// ===========================================================
