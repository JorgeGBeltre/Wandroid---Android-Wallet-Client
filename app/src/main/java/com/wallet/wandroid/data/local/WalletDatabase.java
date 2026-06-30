package com.wallet.wandroid.data.local;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/**
 * Base de datos Room centralizada para la Wallet.
 * 
 * === ESTRATEGIA DE MIGRACIONES EN PRODUCCIÓN ===
 * 
 * 1. ¿CUÁNDO CREAR UNA MIGRACIÓN?:
 *    Se debe crear una migración siempre que cambie el esquema de la base de datos (añadir/quitar
 *    tablas, añadir/modificar columnas o cambiar restricciones de clave).
 * 
 * 2. CÓMO VERSIONARLAS:
 *    - El número de versión de la base de datos (@Database(version = N)) se incrementa secuencialmente en 1.
 *    - Se define una constante de tipo `Migration` especificando la versión inicial y final. Por ejemplo:
 *      `static final Migration MIGRATION_1_2 = new Migration(1, 2) { ... }`
 *    - Se agrega esta migración a la construcción de Room usando `.addMigrations(MIGRATION_1_2)`.
 * 
 * 3. ESTRATEGIA DE ROLLBACK (RETROCESO):
 *    - SQLite y Room no soportan rollbacks de esquema automáticos en actualizaciones de producción.
 *    - Para realizar un rollback, se debe lanzar una nueva versión de la app que incremente la versión de la base
 *      de datos (por ejemplo, a versión 3) y defina un objeto `Migration(2, 3)` cuyo código SQL revierta los cambios
 *      (e.g. elimine la tabla o columna agregada).
 *    - En entornos de desarrollo o pruebas locales se puede usar `.fallbackToDestructiveMigration()`
 *      para evitar caídas debido a versiones de esquema incompatibles limpiando toda la base de datos,
 *      pero esto NUNCA debe estar habilitado en compilaciones de producción porque borraría los datos del usuario.
 * 
 * 4. COMPATIBILIDAD ENTRE VERSIONES:
 *    - Diseñar los campos nuevos como opcionales (NULL en SQL) o con valores por defecto (DEFAULT)
 *      para evitar que la app falle si hay discrepancias de esquema.
 *    - Realizar pruebas unitarias automatizadas de migración usando `MigrationTestHelper` para verificar
 *      que los datos previos del usuario sobrevivan a la actualización.
 */
@Database(entities = {WalletEntity.class, CardEntity.class, TransactionEntity.class}, version = 2, exportSchema = false)
@TypeConverters({Converters.class})
public abstract class WalletDatabase extends RoomDatabase {
    
    public abstract WalletDao walletDao();
    public abstract CardDao cardDao();
    public abstract TransactionDao transactionDao();

    // Ejemplo de definición de migración (de versión 1 a 2) para el futuro:
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            // Ejemplo: database.execSQL("ALTER TABLE wallets ADD COLUMN custom_label TEXT DEFAULT ''");
        }
    };
}
