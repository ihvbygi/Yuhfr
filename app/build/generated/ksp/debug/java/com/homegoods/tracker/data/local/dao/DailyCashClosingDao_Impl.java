package com.homegoods.tracker.data.local.dao;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.homegoods.tracker.data.local.entity.DailyCashClosingEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class DailyCashClosingDao_Impl implements DailyCashClosingDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<DailyCashClosingEntity> __insertionAdapterOfDailyCashClosingEntity;

  public DailyCashClosingDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfDailyCashClosingEntity = new EntityInsertionAdapter<DailyCashClosingEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `daily_cash_closings` (`id`,`uuid`,`dateEpochMillis`,`locationCode`,`closedByWorkerId`,`expectedCash`,`countedCash`,`variance`,`note`,`updatedAt`,`isSynced`,`isDeleted`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final DailyCashClosingEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUuid());
        statement.bindLong(3, entity.getDateEpochMillis());
        statement.bindString(4, entity.getLocationCode());
        statement.bindLong(5, entity.getClosedByWorkerId());
        statement.bindDouble(6, entity.getExpectedCash());
        statement.bindDouble(7, entity.getCountedCash());
        statement.bindDouble(8, entity.getVariance());
        statement.bindString(9, entity.getNote());
        statement.bindLong(10, entity.getUpdatedAt());
        final int _tmp = entity.isSynced() ? 1 : 0;
        statement.bindLong(11, _tmp);
        final int _tmp_1 = entity.isDeleted() ? 1 : 0;
        statement.bindLong(12, _tmp_1);
      }
    };
  }

  @Override
  public Object insert(final DailyCashClosingEntity closing,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfDailyCashClosingEntity.insertAndReturnId(closing);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<DailyCashClosingEntity>> observeAll() {
    final String _sql = "SELECT * FROM daily_cash_closings WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"daily_cash_closings"}, new Callable<List<DailyCashClosingEntity>>() {
      @Override
      @NonNull
      public List<DailyCashClosingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfDateEpochMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateEpochMillis");
          final int _cursorIndexOfLocationCode = CursorUtil.getColumnIndexOrThrow(_cursor, "locationCode");
          final int _cursorIndexOfClosedByWorkerId = CursorUtil.getColumnIndexOrThrow(_cursor, "closedByWorkerId");
          final int _cursorIndexOfExpectedCash = CursorUtil.getColumnIndexOrThrow(_cursor, "expectedCash");
          final int _cursorIndexOfCountedCash = CursorUtil.getColumnIndexOrThrow(_cursor, "countedCash");
          final int _cursorIndexOfVariance = CursorUtil.getColumnIndexOrThrow(_cursor, "variance");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsSynced = CursorUtil.getColumnIndexOrThrow(_cursor, "isSynced");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<DailyCashClosingEntity> _result = new ArrayList<DailyCashClosingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final DailyCashClosingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final long _tmpDateEpochMillis;
            _tmpDateEpochMillis = _cursor.getLong(_cursorIndexOfDateEpochMillis);
            final String _tmpLocationCode;
            _tmpLocationCode = _cursor.getString(_cursorIndexOfLocationCode);
            final long _tmpClosedByWorkerId;
            _tmpClosedByWorkerId = _cursor.getLong(_cursorIndexOfClosedByWorkerId);
            final double _tmpExpectedCash;
            _tmpExpectedCash = _cursor.getDouble(_cursorIndexOfExpectedCash);
            final double _tmpCountedCash;
            _tmpCountedCash = _cursor.getDouble(_cursorIndexOfCountedCash);
            final double _tmpVariance;
            _tmpVariance = _cursor.getDouble(_cursorIndexOfVariance);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsSynced;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSynced);
            _tmpIsSynced = _tmp != 0;
            final boolean _tmpIsDeleted;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_1 != 0;
            _item = new DailyCashClosingEntity(_tmpId,_tmpUuid,_tmpDateEpochMillis,_tmpLocationCode,_tmpClosedByWorkerId,_tmpExpectedCash,_tmpCountedCash,_tmpVariance,_tmpNote,_tmpUpdatedAt,_tmpIsSynced,_tmpIsDeleted);
            _result.add(_item);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
