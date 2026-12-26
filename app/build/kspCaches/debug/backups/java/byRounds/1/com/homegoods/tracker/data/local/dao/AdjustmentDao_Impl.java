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
import com.homegoods.tracker.data.local.entity.AdjustmentEntity;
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
public final class AdjustmentDao_Impl implements AdjustmentDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<AdjustmentEntity> __insertionAdapterOfAdjustmentEntity;

  private final SharedSQLiteStatement __preparedStmtOfSoftDelete;

  public AdjustmentDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfAdjustmentEntity = new EntityInsertionAdapter<AdjustmentEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `adjustments` (`id`,`uuid`,`dateEpochMillis`,`locationCode`,`productId`,`qtyChange`,`reason`,`recordedByWorkerId`,`updatedAt`,`isSynced`,`isDeleted`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AdjustmentEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUuid());
        statement.bindLong(3, entity.getDateEpochMillis());
        statement.bindString(4, entity.getLocationCode());
        statement.bindLong(5, entity.getProductId());
        statement.bindDouble(6, entity.getQtyChange());
        statement.bindString(7, entity.getReason());
        if (entity.getRecordedByWorkerId() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getRecordedByWorkerId());
        }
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
        final String _query = "UPDATE adjustments SET isDeleted = 1, updatedAt = ?, isSynced = 0 WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final AdjustmentEntity adjustment,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfAdjustmentEntity.insertAndReturnId(adjustment);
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
  public Flow<List<AdjustmentEntity>> observeAll() {
    final String _sql = "SELECT * FROM adjustments WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"adjustments"}, new Callable<List<AdjustmentEntity>>() {
      @Override
      @NonNull
      public List<AdjustmentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfDateEpochMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateEpochMillis");
          final int _cursorIndexOfLocationCode = CursorUtil.getColumnIndexOrThrow(_cursor, "locationCode");
          final int _cursorIndexOfProductId = CursorUtil.getColumnIndexOrThrow(_cursor, "productId");
          final int _cursorIndexOfQtyChange = CursorUtil.getColumnIndexOrThrow(_cursor, "qtyChange");
          final int _cursorIndexOfReason = CursorUtil.getColumnIndexOrThrow(_cursor, "reason");
          final int _cursorIndexOfRecordedByWorkerId = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedByWorkerId");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsSynced = CursorUtil.getColumnIndexOrThrow(_cursor, "isSynced");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<AdjustmentEntity> _result = new ArrayList<AdjustmentEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AdjustmentEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final long _tmpDateEpochMillis;
            _tmpDateEpochMillis = _cursor.getLong(_cursorIndexOfDateEpochMillis);
            final String _tmpLocationCode;
            _tmpLocationCode = _cursor.getString(_cursorIndexOfLocationCode);
            final long _tmpProductId;
            _tmpProductId = _cursor.getLong(_cursorIndexOfProductId);
            final double _tmpQtyChange;
            _tmpQtyChange = _cursor.getDouble(_cursorIndexOfQtyChange);
            final String _tmpReason;
            _tmpReason = _cursor.getString(_cursorIndexOfReason);
            final Long _tmpRecordedByWorkerId;
            if (_cursor.isNull(_cursorIndexOfRecordedByWorkerId)) {
              _tmpRecordedByWorkerId = null;
            } else {
              _tmpRecordedByWorkerId = _cursor.getLong(_cursorIndexOfRecordedByWorkerId);
            }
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
            _item = new AdjustmentEntity(_tmpId,_tmpUuid,_tmpDateEpochMillis,_tmpLocationCode,_tmpProductId,_tmpQtyChange,_tmpReason,_tmpRecordedByWorkerId,_tmpUpdatedAt,_tmpIsSynced,_tmpIsDeleted);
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
