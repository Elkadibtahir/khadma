package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;

public class AdminLogDao {

    private final KhadmaDbHelper dbHelper;

    public AdminLogDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long logAdminAction(long adminId, String action, String typeCible, long cibleId,
                               String details) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_ADMIN_ID, adminId);
        values.put(KhadmaContract.COL_ACTION, action);
        values.put(KhadmaContract.COL_TYPE_CIBLE, typeCible);
        values.put(KhadmaContract.COL_CIBLE_ID, cibleId);
        values.put(KhadmaContract.COL_DETAILS, details);
        values.put(KhadmaContract.COL_HORODATAGE, System.currentTimeMillis());
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_ADMIN_LOGS, null, values);
    }

    public Cursor getRecentAdminLogs(int limite) {
        return dbHelper.getReadableDatabase().rawQuery(
                "SELECT id AS _id, admin_id, action, type_cible, cible_id, details, horodatage FROM "
                        + KhadmaContract.TABLE_ADMIN_LOGS
                        + " ORDER BY horodatage DESC, id DESC LIMIT " + limite, null);
    }

    public int clearOldAdminLogs(long avant) {
        return dbHelper.getWritableDatabase().delete(KhadmaContract.TABLE_ADMIN_LOGS,
                "horodatage < CAST(? AS INTEGER)", Sql.texte(avant));
    }
}
