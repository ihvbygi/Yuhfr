package com.homegoods.tracker.data.local.dao;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.homegoods.tracker.data.local.entity.SewingEntity;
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
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class SewingDao_Impl implements SewingDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<SewingEntity> __insertionAdapterOfSewingEntity;

  private final SharedSQLiteStatement __preparedStmtOfSoftDelete;

  public SewingDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfSewingEntity = new EntityInsertionAdapter<SewingEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `sewing` (`id`,`uuid`,`dateEpochMillis`,`workerId`,`clothGivenMeters`,`coversReturned`,`ratePerPieceUsed`,`note`,`updatedAt`,`isSynced`,`isDeleted`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SewingEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUuid());
        statement.bindLong(3, entity.getDateEpochMillis());
        statement.bindLong(4, entity.getWorkerId());
        statement.bindDouble(5, entity.getClothGivenMeters());
        statement.bindDouble(6, entity.getCoversReturned());
        statement.bindDouble(7, entity.getRatePerPieceUsed());
        statement.bindString(8, entity.getNote());
        statement.bindLong(9, entity.getUpdatedAt());
        final int _tmp = entity.isSynced() ? 1 : 0;
        statement.bindLong(10, _tmp);
        final int _tmp_1 = entity.isDeleted() ? 1 : 0;
        statement.bindLong(11, _tmp_1);
      }
    };
    this.__preparedStmtOfSoftDelete = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sewing SET isDeleted = 1, updatedAt = ?, isSynced = 0 WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final SewingEntity sewing, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfSewingEntity.insertAndReturnId(sewing);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object softDelete(final long id, final long now,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSoftDelete.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, now);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfSoftDelete.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<SewingEntity>> observeAll() {
    final String _sql = "SELECT * FROM sewing WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"sewing"}, new Callable<List<SewingEntity>>() {
      @Override
      @NonNull
      public List<SewingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfDateEpochMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateEpochMillis");
          final int _cursorIndexOfWorkerId = CursorUtil.getColumnIndexOrThrow(_cursor, "workerId");
          final int _cursorIndexOfClothGivenMeters = CursorUtil.getColumnIndexOrThrow(_cursor, "clothGivenMeters");
          final int _cursorIndexOfCoversReturned = CursorUtil.getColumnIndexOrThrow(_cursor, "coversReturned");
          final int _cursorIndexOfRatePerPieceUsed = CursorUtil.getColumnIndexOrThrow(_cursor, "ratePerPieceUsed");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsSynced = CursorUtil.getColumnIndexOrThrow(_cursor, "isSynced");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<SewingEntity> _result = new ArrayList<SewingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SewingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final long _tmpDateEpochMillis;
            _tmpDateEpochMillis = _cursor.getLong(_cursorIndexOfDateEpochMillis);
            final long _tmpWorkerId;
            _tmpWorkerId = _cursor.getLong(_cursorIndexOfWorkerId);
            final double _tmpClothGivenMeters;
            _tmpClothGivenMeters = _cursor.getDouble(_cursorIndexOfClothGivenMeters);
            final double _tmpCoversReturned;
            _tmpCoversReturned = _cursor.getDouble(_cursorIndexOfCoversReturned);
            final double _tmpRatePerPieceUsed;
            _tmpRatePerPieceUsed = _cursor.getDouble(_cursorIndexOfRatePerPieceUsed);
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
            _item = new SewingEntity(_tmpId,_tmpUuid,_tmpDateEpochMillis,_tmpWorkerId,_tmpClothGivenMeters,_tmpCoversReturned,_tmpRatePerPieceUsed,_tmpNote,_tmpUpdatedAt,_tmpIsSynced,_tmpIsDeleted);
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
