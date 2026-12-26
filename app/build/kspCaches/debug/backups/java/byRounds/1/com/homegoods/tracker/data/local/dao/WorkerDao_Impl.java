package com.homegoods.tracker.data.local.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.homegoods.tracker.data.local.Converters;
import com.homegoods.tracker.data.local.entity.UserRole;
import com.homegoods.tracker.data.local.entity.WorkerEntity;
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
public final class WorkerDao_Impl implements WorkerDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<WorkerEntity> __insertionAdapterOfWorkerEntity;

  private final Converters __converters = new Converters();

  private final EntityInsertionAdapter<WorkerEntity> __insertionAdapterOfWorkerEntity_1;

  private final EntityDeletionOrUpdateAdapter<WorkerEntity> __updateAdapterOfWorkerEntity;

  public WorkerDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfWorkerEntity = new EntityInsertionAdapter<WorkerEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `workers` (`id`,`uuid`,`name`,`role`,`assignedLocation`,`ratePerPiece`,`baseMonthlySalary`,`monthsWorked`,`pinHash`,`pinSalt`,`isActive`,`updatedAt`,`isSynced`,`isDeleted`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final WorkerEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUuid());
        statement.bindString(3, entity.getName());
        final String _tmp = __converters.fromUserRole(entity.getRole());
        statement.bindString(4, _tmp);
        if (entity.getAssignedLocation() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getAssignedLocation());
        }
        statement.bindDouble(6, entity.getRatePerPiece());
        statement.bindDouble(7, entity.getBaseMonthlySalary());
        statement.bindDouble(8, entity.getMonthsWorked());
        statement.bindString(9, entity.getPinHash());
        statement.bindString(10, entity.getPinSalt());
        final int _tmp_1 = entity.isActive() ? 1 : 0;
        statement.bindLong(11, _tmp_1);
        statement.bindLong(12, entity.getUpdatedAt());
        final int _tmp_2 = entity.isSynced() ? 1 : 0;
        statement.bindLong(13, _tmp_2);
        final int _tmp_3 = entity.isDeleted() ? 1 : 0;
        statement.bindLong(14, _tmp_3);
      }
    };
    this.__insertionAdapterOfWorkerEntity_1 = new EntityInsertionAdapter<WorkerEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR IGNORE INTO `workers` (`id`,`uuid`,`name`,`role`,`assignedLocation`,`ratePerPiece`,`baseMonthlySalary`,`monthsWorked`,`pinHash`,`pinSalt`,`isActive`,`updatedAt`,`isSynced`,`isDeleted`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final WorkerEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUuid());
        statement.bindString(3, entity.getName());
        final String _tmp = __converters.fromUserRole(entity.getRole());
        statement.bindString(4, _tmp);
        if (entity.getAssignedLocation() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getAssignedLocation());
        }
        statement.bindDouble(6, entity.getRatePerPiece());
        statement.bindDouble(7, entity.getBaseMonthlySalary());
        statement.bindDouble(8, entity.getMonthsWorked());
        statement.bindString(9, entity.getPinHash());
        statement.bindString(10, entity.getPinSalt());
        final int _tmp_1 = entity.isActive() ? 1 : 0;
        statement.bindLong(11, _tmp_1);
        statement.bindLong(12, entity.getUpdatedAt());
        final int _tmp_2 = entity.isSynced() ? 1 : 0;
        statement.bindLong(13, _tmp_2);
        final int _tmp_3 = entity.isDeleted() ? 1 : 0;
        statement.bindLong(14, _tmp_3);
      }
    };
    this.__updateAdapterOfWorkerEntity = new EntityDeletionOrUpdateAdapter<WorkerEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `workers` SET `id` = ?,`uuid` = ?,`name` = ?,`role` = ?,`assignedLocation` = ?,`ratePerPiece` = ?,`baseMonthlySalary` = ?,`monthsWorked` = ?,`pinHash` = ?,`pinSalt` = ?,`isActive` = ?,`updatedAt` = ?,`isSynced` = ?,`isDeleted` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final WorkerEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUuid());
        statement.bindString(3, entity.getName());
        final String _tmp = __converters.fromUserRole(entity.getRole());
        statement.bindString(4, _tmp);
        if (entity.getAssignedLocation() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getAssignedLocation());
        }
        statement.bindDouble(6, entity.getRatePerPiece());
        statement.bindDouble(7, entity.getBaseMonthlySalary());
        statement.bindDouble(8, entity.getMonthsWorked());
        statement.bindString(9, entity.getPinHash());
        statement.bindString(10, entity.getPinSalt());
        final int _tmp_1 = entity.isActive() ? 1 : 0;
        statement.bindLong(11, _tmp_1);
        statement.bindLong(12, entity.getUpdatedAt());
        final int _tmp_2 = entity.isSynced() ? 1 : 0;
        statement.bindLong(13, _tmp_2);
        final int _tmp_3 = entity.isDeleted() ? 1 : 0;
        statement.bindLong(14, _tmp_3);
        statement.bindLong(15, entity.getId());
      }
    };
  }

  @Override
  public Object insert(final WorkerEntity worker, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfWorkerEntity.insertAndReturnId(worker);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<WorkerEntity> workers,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfWorkerEntity_1.insert(workers);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final WorkerEntity worker, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfWorkerEntity.handle(worker);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<WorkerEntity>> observeAll() {
    final String _sql = "SELECT * FROM workers WHERE isDeleted = 0 ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"workers"}, new Callable<List<WorkerEntity>>() {
      @Override
      @NonNull
      public List<WorkerEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfRole = CursorUtil.getColumnIndexOrThrow(_cursor, "role");
          final int _cursorIndexOfAssignedLocation = CursorUtil.getColumnIndexOrThrow(_cursor, "assignedLocation");
          final int _cursorIndexOfRatePerPiece = CursorUtil.getColumnIndexOrThrow(_cursor, "ratePerPiece");
          final int _cursorIndexOfBaseMonthlySalary = CursorUtil.getColumnIndexOrThrow(_cursor, "baseMonthlySalary");
          final int _cursorIndexOfMonthsWorked = CursorUtil.getColumnIndexOrThrow(_cursor, "monthsWorked");
          final int _cursorIndexOfPinHash = CursorUtil.getColumnIndexOrThrow(_cursor, "pinHash");
          final int _cursorIndexOfPinSalt = CursorUtil.getColumnIndexOrThrow(_cursor, "pinSalt");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsSynced = CursorUtil.getColumnIndexOrThrow(_cursor, "isSynced");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<WorkerEntity> _result = new ArrayList<WorkerEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final WorkerEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final UserRole _tmpRole;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfRole);
            _tmpRole = __converters.toUserRole(_tmp);
            final String _tmpAssignedLocation;
            if (_cursor.isNull(_cursorIndexOfAssignedLocation)) {
              _tmpAssignedLocation = null;
            } else {
              _tmpAssignedLocation = _cursor.getString(_cursorIndexOfAssignedLocation);
            }
            final double _tmpRatePerPiece;
            _tmpRatePerPiece = _cursor.getDouble(_cursorIndexOfRatePerPiece);
            final double _tmpBaseMonthlySalary;
            _tmpBaseMonthlySalary = _cursor.getDouble(_cursorIndexOfBaseMonthlySalary);
            final double _tmpMonthsWorked;
            _tmpMonthsWorked = _cursor.getDouble(_cursorIndexOfMonthsWorked);
            final String _tmpPinHash;
            _tmpPinHash = _cursor.getString(_cursorIndexOfPinHash);
            final String _tmpPinSalt;
            _tmpPinSalt = _cursor.getString(_cursorIndexOfPinSalt);
            final boolean _tmpIsActive;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsActive);
            _tmpIsActive = _tmp_1 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsSynced;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsSynced);
            _tmpIsSynced = _tmp_2 != 0;
            final boolean _tmpIsDeleted;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_3 != 0;
            _item = new WorkerEntity(_tmpId,_tmpUuid,_tmpName,_tmpRole,_tmpAssignedLocation,_tmpRatePerPiece,_tmpBaseMonthlySalary,_tmpMonthsWorked,_tmpPinHash,_tmpPinSalt,_tmpIsActive,_tmpUpdatedAt,_tmpIsSynced,_tmpIsDeleted);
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

  @Override
  public Object getActive(final Continuation<? super List<WorkerEntity>> $completion) {
    final String _sql = "SELECT * FROM workers WHERE isDeleted = 0 AND isActive = 1 ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<WorkerEntity>>() {
      @Override
      @NonNull
      public List<WorkerEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfRole = CursorUtil.getColumnIndexOrThrow(_cursor, "role");
          final int _cursorIndexOfAssignedLocation = CursorUtil.getColumnIndexOrThrow(_cursor, "assignedLocation");
          final int _cursorIndexOfRatePerPiece = CursorUtil.getColumnIndexOrThrow(_cursor, "ratePerPiece");
          final int _cursorIndexOfBaseMonthlySalary = CursorUtil.getColumnIndexOrThrow(_cursor, "baseMonthlySalary");
          final int _cursorIndexOfMonthsWorked = CursorUtil.getColumnIndexOrThrow(_cursor, "monthsWorked");
          final int _cursorIndexOfPinHash = CursorUtil.getColumnIndexOrThrow(_cursor, "pinHash");
          final int _cursorIndexOfPinSalt = CursorUtil.getColumnIndexOrThrow(_cursor, "pinSalt");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsSynced = CursorUtil.getColumnIndexOrThrow(_cursor, "isSynced");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<WorkerEntity> _result = new ArrayList<WorkerEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final WorkerEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final UserRole _tmpRole;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfRole);
            _tmpRole = __converters.toUserRole(_tmp);
            final String _tmpAssignedLocation;
            if (_cursor.isNull(_cursorIndexOfAssignedLocation)) {
              _tmpAssignedLocation = null;
            } else {
              _tmpAssignedLocation = _cursor.getString(_cursorIndexOfAssignedLocation);
            }
            final double _tmpRatePerPiece;
            _tmpRatePerPiece = _cursor.getDouble(_cursorIndexOfRatePerPiece);
            final double _tmpBaseMonthlySalary;
            _tmpBaseMonthlySalary = _cursor.getDouble(_cursorIndexOfBaseMonthlySalary);
            final double _tmpMonthsWorked;
            _tmpMonthsWorked = _cursor.getDouble(_cursorIndexOfMonthsWorked);
            final String _tmpPinHash;
            _tmpPinHash = _cursor.getString(_cursorIndexOfPinHash);
            final String _tmpPinSalt;
            _tmpPinSalt = _cursor.getString(_cursorIndexOfPinSalt);
            final boolean _tmpIsActive;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsActive);
            _tmpIsActive = _tmp_1 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsSynced;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsSynced);
            _tmpIsSynced = _tmp_2 != 0;
            final boolean _tmpIsDeleted;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_3 != 0;
            _item = new WorkerEntity(_tmpId,_tmpUuid,_tmpName,_tmpRole,_tmpAssignedLocation,_tmpRatePerPiece,_tmpBaseMonthlySalary,_tmpMonthsWorked,_tmpPinHash,_tmpPinSalt,_tmpIsActive,_tmpUpdatedAt,_tmpIsSynced,_tmpIsDeleted);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getById(final long id, final Continuation<? super WorkerEntity> $completion) {
    final String _sql = "SELECT * FROM workers WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<WorkerEntity>() {
      @Override
      @Nullable
      public WorkerEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfRole = CursorUtil.getColumnIndexOrThrow(_cursor, "role");
          final int _cursorIndexOfAssignedLocation = CursorUtil.getColumnIndexOrThrow(_cursor, "assignedLocation");
          final int _cursorIndexOfRatePerPiece = CursorUtil.getColumnIndexOrThrow(_cursor, "ratePerPiece");
          final int _cursorIndexOfBaseMonthlySalary = CursorUtil.getColumnIndexOrThrow(_cursor, "baseMonthlySalary");
          final int _cursorIndexOfMonthsWorked = CursorUtil.getColumnIndexOrThrow(_cursor, "monthsWorked");
          final int _cursorIndexOfPinHash = CursorUtil.getColumnIndexOrThrow(_cursor, "pinHash");
          final int _cursorIndexOfPinSalt = CursorUtil.getColumnIndexOrThrow(_cursor, "pinSalt");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsSynced = CursorUtil.getColumnIndexOrThrow(_cursor, "isSynced");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final WorkerEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final UserRole _tmpRole;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfRole);
            _tmpRole = __converters.toUserRole(_tmp);
            final String _tmpAssignedLocation;
            if (_cursor.isNull(_cursorIndexOfAssignedLocation)) {
              _tmpAssignedLocation = null;
            } else {
              _tmpAssignedLocation = _cursor.getString(_cursorIndexOfAssignedLocation);
            }
            final double _tmpRatePerPiece;
            _tmpRatePerPiece = _cursor.getDouble(_cursorIndexOfRatePerPiece);
            final double _tmpBaseMonthlySalary;
            _tmpBaseMonthlySalary = _cursor.getDouble(_cursorIndexOfBaseMonthlySalary);
            final double _tmpMonthsWorked;
            _tmpMonthsWorked = _cursor.getDouble(_cursorIndexOfMonthsWorked);
            final String _tmpPinHash;
            _tmpPinHash = _cursor.getString(_cursorIndexOfPinHash);
            final String _tmpPinSalt;
            _tmpPinSalt = _cursor.getString(_cursorIndexOfPinSalt);
            final boolean _tmpIsActive;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsActive);
            _tmpIsActive = _tmp_1 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsSynced;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsSynced);
            _tmpIsSynced = _tmp_2 != 0;
            final boolean _tmpIsDeleted;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_3 != 0;
            _result = new WorkerEntity(_tmpId,_tmpUuid,_tmpName,_tmpRole,_tmpAssignedLocation,_tmpRatePerPiece,_tmpBaseMonthlySalary,_tmpMonthsWorked,_tmpPinHash,_tmpPinSalt,_tmpIsActive,_tmpUpdatedAt,_tmpIsSynced,_tmpIsDeleted);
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
