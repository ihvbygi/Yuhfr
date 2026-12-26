package com.homegoods.tracker.data.local.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.homegoods.tracker.data.local.entity.AppSettingsEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class SettingsDao_Impl implements SettingsDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<AppSettingsEntity> __insertionAdapterOfAppSettingsEntity;

  public SettingsDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfAppSettingsEntity = new EntityInsertionAdapter<AppSettingsEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `app_settings` (`id`,`businessName`,`storageName`,`shop1Name`,`shop2Name`,`generalExpenseName`,`dailyExtraBirr`,`monthlyExtraBirr`,`currencySymbol`,`syncEnabled`,`lastSyncedAt`,`updatedAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AppSettingsEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getBusinessName());
        statement.bindString(3, entity.getStorageName());
        statement.bindString(4, entity.getShop1Name());
        statement.bindString(5, entity.getShop2Name());
        statement.bindString(6, entity.getGeneralExpenseName());
        statement.bindDouble(7, entity.getDailyExtraBirr());
        statement.bindDouble(8, entity.getMonthlyExtraBirr());
        statement.bindString(9, entity.getCurrencySymbol());
        final int _tmp = entity.getSyncEnabled() ? 1 : 0;
        statement.bindLong(10, _tmp);
        if (entity.getLastSyncedAt() == null) {
          statement.bindNull(11);
        } else {
          statement.bindLong(11, entity.getLastSyncedAt());
        }
        statement.bindLong(12, entity.getUpdatedAt());
      }
    };
  }

  @Override
  public Object upsert(final AppSettingsEntity settings,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfAppSettingsEntity.insert(settings);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<AppSettingsEntity> observeSettings() {
    final String _sql = "SELECT * FROM app_settings WHERE id = 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"app_settings"}, new Callable<AppSettingsEntity>() {
      @Override
      @Nullable
      public AppSettingsEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBusinessName = CursorUtil.getColumnIndexOrThrow(_cursor, "businessName");
          final int _cursorIndexOfStorageName = CursorUtil.getColumnIndexOrThrow(_cursor, "storageName");
          final int _cursorIndexOfShop1Name = CursorUtil.getColumnIndexOrThrow(_cursor, "shop1Name");
          final int _cursorIndexOfShop2Name = CursorUtil.getColumnIndexOrThrow(_cursor, "shop2Name");
          final int _cursorIndexOfGeneralExpenseName = CursorUtil.getColumnIndexOrThrow(_cursor, "generalExpenseName");
          final int _cursorIndexOfDailyExtraBirr = CursorUtil.getColumnIndexOrThrow(_cursor, "dailyExtraBirr");
          final int _cursorIndexOfMonthlyExtraBirr = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyExtraBirr");
          final int _cursorIndexOfCurrencySymbol = CursorUtil.getColumnIndexOrThrow(_cursor, "currencySymbol");
          final int _cursorIndexOfSyncEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "syncEnabled");
          final int _cursorIndexOfLastSyncedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncedAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final AppSettingsEntity _result;
          if (_cursor.moveToFirst()) {
            final int _tmpId;
            _tmpId = _cursor.getInt(_cursorIndexOfId);
            final String _tmpBusinessName;
            _tmpBusinessName = _cursor.getString(_cursorIndexOfBusinessName);
            final String _tmpStorageName;
            _tmpStorageName = _cursor.getString(_cursorIndexOfStorageName);
            final String _tmpShop1Name;
            _tmpShop1Name = _cursor.getString(_cursorIndexOfShop1Name);
            final String _tmpShop2Name;
            _tmpShop2Name = _cursor.getString(_cursorIndexOfShop2Name);
            final String _tmpGeneralExpenseName;
            _tmpGeneralExpenseName = _cursor.getString(_cursorIndexOfGeneralExpenseName);
            final double _tmpDailyExtraBirr;
            _tmpDailyExtraBirr = _cursor.getDouble(_cursorIndexOfDailyExtraBirr);
            final double _tmpMonthlyExtraBirr;
            _tmpMonthlyExtraBirr = _cursor.getDouble(_cursorIndexOfMonthlyExtraBirr);
            final String _tmpCurrencySymbol;
            _tmpCurrencySymbol = _cursor.getString(_cursorIndexOfCurrencySymbol);
            final boolean _tmpSyncEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfSyncEnabled);
            _tmpSyncEnabled = _tmp != 0;
            final Long _tmpLastSyncedAt;
            if (_cursor.isNull(_cursorIndexOfLastSyncedAt)) {
              _tmpLastSyncedAt = null;
            } else {
              _tmpLastSyncedAt = _cursor.getLong(_cursorIndexOfLastSyncedAt);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new AppSettingsEntity(_tmpId,_tmpBusinessName,_tmpStorageName,_tmpShop1Name,_tmpShop2Name,_tmpGeneralExpenseName,_tmpDailyExtraBirr,_tmpMonthlyExtraBirr,_tmpCurrencySymbol,_tmpSyncEnabled,_tmpLastSyncedAt,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getSettings(final Continuation<? super AppSettingsEntity> $completion) {
    final String _sql = "SELECT * FROM app_settings WHERE id = 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<AppSettingsEntity>() {
      @Override
      @Nullable
      public AppSettingsEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBusinessName = CursorUtil.getColumnIndexOrThrow(_cursor, "businessName");
          final int _cursorIndexOfStorageName = CursorUtil.getColumnIndexOrThrow(_cursor, "storageName");
          final int _cursorIndexOfShop1Name = CursorUtil.getColumnIndexOrThrow(_cursor, "shop1Name");
          final int _cursorIndexOfShop2Name = CursorUtil.getColumnIndexOrThrow(_cursor, "shop2Name");
          final int _cursorIndexOfGeneralExpenseName = CursorUtil.getColumnIndexOrThrow(_cursor, "generalExpenseName");
          final int _cursorIndexOfDailyExtraBirr = CursorUtil.getColumnIndexOrThrow(_cursor, "dailyExtraBirr");
          final int _cursorIndexOfMonthlyExtraBirr = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyExtraBirr");
          final int _cursorIndexOfCurrencySymbol = CursorUtil.getColumnIndexOrThrow(_cursor, "currencySymbol");
          final int _cursorIndexOfSyncEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "syncEnabled");
          final int _cursorIndexOfLastSyncedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncedAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final AppSettingsEntity _result;
          if (_cursor.moveToFirst()) {
            final int _tmpId;
            _tmpId = _cursor.getInt(_cursorIndexOfId);
            final String _tmpBusinessName;
            _tmpBusinessName = _cursor.getString(_cursorIndexOfBusinessName);
            final String _tmpStorageName;
            _tmpStorageName = _cursor.getString(_cursorIndexOfStorageName);
            final String _tmpShop1Name;
            _tmpShop1Name = _cursor.getString(_cursorIndexOfShop1Name);
            final String _tmpShop2Name;
            _tmpShop2Name = _cursor.getString(_cursorIndexOfShop2Name);
            final String _tmpGeneralExpenseName;
            _tmpGeneralExpenseName = _cursor.getString(_cursorIndexOfGeneralExpenseName);
            final double _tmpDailyExtraBirr;
            _tmpDailyExtraBirr = _cursor.getDouble(_cursorIndexOfDailyExtraBirr);
            final double _tmpMonthlyExtraBirr;
            _tmpMonthlyExtraBirr = _cursor.getDouble(_cursorIndexOfMonthlyExtraBirr);
            final String _tmpCurrencySymbol;
            _tmpCurrencySymbol = _cursor.getString(_cursorIndexOfCurrencySymbol);
            final boolean _tmpSyncEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfSyncEnabled);
            _tmpSyncEnabled = _tmp != 0;
            final Long _tmpLastSyncedAt;
            if (_cursor.isNull(_cursorIndexOfLastSyncedAt)) {
              _tmpLastSyncedAt = null;
            } else {
              _tmpLastSyncedAt = _cursor.getLong(_cursorIndexOfLastSyncedAt);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new AppSettingsEntity(_tmpId,_tmpBusinessName,_tmpStorageName,_tmpShop1Name,_tmpShop2Name,_tmpGeneralExpenseName,_tmpDailyExtraBirr,_tmpMonthlyExtraBirr,_tmpCurrencySymbol,_tmpSyncEnabled,_tmpLastSyncedAt,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
