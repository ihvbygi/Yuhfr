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
import com.homegoods.tracker.data.local.entity.ProductEntity;
import com.homegoods.tracker.data.local.entity.ProductType;
import java.lang.Class;
import java.lang.Double;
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
public final class ProductDao_Impl implements ProductDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<ProductEntity> __insertionAdapterOfProductEntity;

  private final Converters __converters = new Converters();

  private final EntityInsertionAdapter<ProductEntity> __insertionAdapterOfProductEntity_1;

  private final EntityDeletionOrUpdateAdapter<ProductEntity> __updateAdapterOfProductEntity;

  public ProductDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfProductEntity = new EntityInsertionAdapter<ProductEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `products` (`id`,`uuid`,`name`,`category`,`type`,`sellingPrice`,`manualCost`,`lowStockLevel`,`shop1TargetQty`,`shop2TargetQty`,`isActive`,`updatedAt`,`isSynced`,`isDeleted`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ProductEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUuid());
        statement.bindString(3, entity.getName());
        statement.bindString(4, entity.getCategory());
        final String _tmp = __converters.fromProductType(entity.getType());
        statement.bindString(5, _tmp);
        statement.bindDouble(6, entity.getSellingPrice());
        if (entity.getManualCost() == null) {
          statement.bindNull(7);
        } else {
          statement.bindDouble(7, entity.getManualCost());
        }
        if (entity.getLowStockLevel() == null) {
          statement.bindNull(8);
        } else {
          statement.bindDouble(8, entity.getLowStockLevel());
        }
        if (entity.getShop1TargetQty() == null) {
          statement.bindNull(9);
        } else {
          statement.bindDouble(9, entity.getShop1TargetQty());
        }
        if (entity.getShop2TargetQty() == null) {
          statement.bindNull(10);
        } else {
          statement.bindDouble(10, entity.getShop2TargetQty());
        }
        final int _tmp_1 = entity.isActive() ? 1 : 0;
        statement.bindLong(11, _tmp_1);
        statement.bindLong(12, entity.getUpdatedAt());
        final int _tmp_2 = entity.isSynced() ? 1 : 0;
        statement.bindLong(13, _tmp_2);
        final int _tmp_3 = entity.isDeleted() ? 1 : 0;
        statement.bindLong(14, _tmp_3);
      }
    };
    this.__insertionAdapterOfProductEntity_1 = new EntityInsertionAdapter<ProductEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR IGNORE INTO `products` (`id`,`uuid`,`name`,`category`,`type`,`sellingPrice`,`manualCost`,`lowStockLevel`,`shop1TargetQty`,`shop2TargetQty`,`isActive`,`updatedAt`,`isSynced`,`isDeleted`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ProductEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUuid());
        statement.bindString(3, entity.getName());
        statement.bindString(4, entity.getCategory());
        final String _tmp = __converters.fromProductType(entity.getType());
        statement.bindString(5, _tmp);
        statement.bindDouble(6, entity.getSellingPrice());
        if (entity.getManualCost() == null) {
          statement.bindNull(7);
        } else {
          statement.bindDouble(7, entity.getManualCost());
        }
        if (entity.getLowStockLevel() == null) {
          statement.bindNull(8);
        } else {
          statement.bindDouble(8, entity.getLowStockLevel());
        }
        if (entity.getShop1TargetQty() == null) {
          statement.bindNull(9);
        } else {
          statement.bindDouble(9, entity.getShop1TargetQty());
        }
        if (entity.getShop2TargetQty() == null) {
          statement.bindNull(10);
        } else {
          statement.bindDouble(10, entity.getShop2TargetQty());
        }
        final int _tmp_1 = entity.isActive() ? 1 : 0;
        statement.bindLong(11, _tmp_1);
        statement.bindLong(12, entity.getUpdatedAt());
        final int _tmp_2 = entity.isSynced() ? 1 : 0;
        statement.bindLong(13, _tmp_2);
        final int _tmp_3 = entity.isDeleted() ? 1 : 0;
        statement.bindLong(14, _tmp_3);
      }
    };
    this.__updateAdapterOfProductEntity = new EntityDeletionOrUpdateAdapter<ProductEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `products` SET `id` = ?,`uuid` = ?,`name` = ?,`category` = ?,`type` = ?,`sellingPrice` = ?,`manualCost` = ?,`lowStockLevel` = ?,`shop1TargetQty` = ?,`shop2TargetQty` = ?,`isActive` = ?,`updatedAt` = ?,`isSynced` = ?,`isDeleted` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ProductEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUuid());
        statement.bindString(3, entity.getName());
        statement.bindString(4, entity.getCategory());
        final String _tmp = __converters.fromProductType(entity.getType());
        statement.bindString(5, _tmp);
        statement.bindDouble(6, entity.getSellingPrice());
        if (entity.getManualCost() == null) {
          statement.bindNull(7);
        } else {
          statement.bindDouble(7, entity.getManualCost());
        }
        if (entity.getLowStockLevel() == null) {
          statement.bindNull(8);
        } else {
          statement.bindDouble(8, entity.getLowStockLevel());
        }
        if (entity.getShop1TargetQty() == null) {
          statement.bindNull(9);
        } else {
          statement.bindDouble(9, entity.getShop1TargetQty());
        }
        if (entity.getShop2TargetQty() == null) {
          statement.bindNull(10);
        } else {
          statement.bindDouble(10, entity.getShop2TargetQty());
        }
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
  public Object insert(final ProductEntity product, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfProductEntity.insertAndReturnId(product);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<ProductEntity> products,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfProductEntity_1.insert(products);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final ProductEntity product, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfProductEntity.handle(product);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<ProductEntity>> observeAll() {
    final String _sql = "SELECT * FROM products WHERE isDeleted = 0 ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"products"}, new Callable<List<ProductEntity>>() {
      @Override
      @NonNull
      public List<ProductEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfSellingPrice = CursorUtil.getColumnIndexOrThrow(_cursor, "sellingPrice");
          final int _cursorIndexOfManualCost = CursorUtil.getColumnIndexOrThrow(_cursor, "manualCost");
          final int _cursorIndexOfLowStockLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "lowStockLevel");
          final int _cursorIndexOfShop1TargetQty = CursorUtil.getColumnIndexOrThrow(_cursor, "shop1TargetQty");
          final int _cursorIndexOfShop2TargetQty = CursorUtil.getColumnIndexOrThrow(_cursor, "shop2TargetQty");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsSynced = CursorUtil.getColumnIndexOrThrow(_cursor, "isSynced");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<ProductEntity> _result = new ArrayList<ProductEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ProductEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final ProductType _tmpType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfType);
            _tmpType = __converters.toProductType(_tmp);
            final double _tmpSellingPrice;
            _tmpSellingPrice = _cursor.getDouble(_cursorIndexOfSellingPrice);
            final Double _tmpManualCost;
            if (_cursor.isNull(_cursorIndexOfManualCost)) {
              _tmpManualCost = null;
            } else {
              _tmpManualCost = _cursor.getDouble(_cursorIndexOfManualCost);
            }
            final Double _tmpLowStockLevel;
            if (_cursor.isNull(_cursorIndexOfLowStockLevel)) {
              _tmpLowStockLevel = null;
            } else {
              _tmpLowStockLevel = _cursor.getDouble(_cursorIndexOfLowStockLevel);
            }
            final Double _tmpShop1TargetQty;
            if (_cursor.isNull(_cursorIndexOfShop1TargetQty)) {
              _tmpShop1TargetQty = null;
            } else {
              _tmpShop1TargetQty = _cursor.getDouble(_cursorIndexOfShop1TargetQty);
            }
            final Double _tmpShop2TargetQty;
            if (_cursor.isNull(_cursorIndexOfShop2TargetQty)) {
              _tmpShop2TargetQty = null;
            } else {
              _tmpShop2TargetQty = _cursor.getDouble(_cursorIndexOfShop2TargetQty);
            }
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
            _item = new ProductEntity(_tmpId,_tmpUuid,_tmpName,_tmpCategory,_tmpType,_tmpSellingPrice,_tmpManualCost,_tmpLowStockLevel,_tmpShop1TargetQty,_tmpShop2TargetQty,_tmpIsActive,_tmpUpdatedAt,_tmpIsSynced,_tmpIsDeleted);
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
  public Object getAll(final Continuation<? super List<ProductEntity>> $completion) {
    final String _sql = "SELECT * FROM products WHERE isDeleted = 0 ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<ProductEntity>>() {
      @Override
      @NonNull
      public List<ProductEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfSellingPrice = CursorUtil.getColumnIndexOrThrow(_cursor, "sellingPrice");
          final int _cursorIndexOfManualCost = CursorUtil.getColumnIndexOrThrow(_cursor, "manualCost");
          final int _cursorIndexOfLowStockLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "lowStockLevel");
          final int _cursorIndexOfShop1TargetQty = CursorUtil.getColumnIndexOrThrow(_cursor, "shop1TargetQty");
          final int _cursorIndexOfShop2TargetQty = CursorUtil.getColumnIndexOrThrow(_cursor, "shop2TargetQty");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsSynced = CursorUtil.getColumnIndexOrThrow(_cursor, "isSynced");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<ProductEntity> _result = new ArrayList<ProductEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ProductEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final ProductType _tmpType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfType);
            _tmpType = __converters.toProductType(_tmp);
            final double _tmpSellingPrice;
            _tmpSellingPrice = _cursor.getDouble(_cursorIndexOfSellingPrice);
            final Double _tmpManualCost;
            if (_cursor.isNull(_cursorIndexOfManualCost)) {
              _tmpManualCost = null;
            } else {
              _tmpManualCost = _cursor.getDouble(_cursorIndexOfManualCost);
            }
            final Double _tmpLowStockLevel;
            if (_cursor.isNull(_cursorIndexOfLowStockLevel)) {
              _tmpLowStockLevel = null;
            } else {
              _tmpLowStockLevel = _cursor.getDouble(_cursorIndexOfLowStockLevel);
            }
            final Double _tmpShop1TargetQty;
            if (_cursor.isNull(_cursorIndexOfShop1TargetQty)) {
              _tmpShop1TargetQty = null;
            } else {
              _tmpShop1TargetQty = _cursor.getDouble(_cursorIndexOfShop1TargetQty);
            }
            final Double _tmpShop2TargetQty;
            if (_cursor.isNull(_cursorIndexOfShop2TargetQty)) {
              _tmpShop2TargetQty = null;
            } else {
              _tmpShop2TargetQty = _cursor.getDouble(_cursorIndexOfShop2TargetQty);
            }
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
            _item = new ProductEntity(_tmpId,_tmpUuid,_tmpName,_tmpCategory,_tmpType,_tmpSellingPrice,_tmpManualCost,_tmpLowStockLevel,_tmpShop1TargetQty,_tmpShop2TargetQty,_tmpIsActive,_tmpUpdatedAt,_tmpIsSynced,_tmpIsDeleted);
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
  public Object getById(final long id, final Continuation<? super ProductEntity> $completion) {
    final String _sql = "SELECT * FROM products WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<ProductEntity>() {
      @Override
      @Nullable
      public ProductEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfSellingPrice = CursorUtil.getColumnIndexOrThrow(_cursor, "sellingPrice");
          final int _cursorIndexOfManualCost = CursorUtil.getColumnIndexOrThrow(_cursor, "manualCost");
          final int _cursorIndexOfLowStockLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "lowStockLevel");
          final int _cursorIndexOfShop1TargetQty = CursorUtil.getColumnIndexOrThrow(_cursor, "shop1TargetQty");
          final int _cursorIndexOfShop2TargetQty = CursorUtil.getColumnIndexOrThrow(_cursor, "shop2TargetQty");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsSynced = CursorUtil.getColumnIndexOrThrow(_cursor, "isSynced");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final ProductEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final ProductType _tmpType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfType);
            _tmpType = __converters.toProductType(_tmp);
            final double _tmpSellingPrice;
            _tmpSellingPrice = _cursor.getDouble(_cursorIndexOfSellingPrice);
            final Double _tmpManualCost;
            if (_cursor.isNull(_cursorIndexOfManualCost)) {
              _tmpManualCost = null;
            } else {
              _tmpManualCost = _cursor.getDouble(_cursorIndexOfManualCost);
            }
            final Double _tmpLowStockLevel;
            if (_cursor.isNull(_cursorIndexOfLowStockLevel)) {
              _tmpLowStockLevel = null;
            } else {
              _tmpLowStockLevel = _cursor.getDouble(_cursorIndexOfLowStockLevel);
            }
            final Double _tmpShop1TargetQty;
            if (_cursor.isNull(_cursorIndexOfShop1TargetQty)) {
              _tmpShop1TargetQty = null;
            } else {
              _tmpShop1TargetQty = _cursor.getDouble(_cursorIndexOfShop1TargetQty);
            }
            final Double _tmpShop2TargetQty;
            if (_cursor.isNull(_cursorIndexOfShop2TargetQty)) {
              _tmpShop2TargetQty = null;
            } else {
              _tmpShop2TargetQty = _cursor.getDouble(_cursorIndexOfShop2TargetQty);
            }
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
            _result = new ProductEntity(_tmpId,_tmpUuid,_tmpName,_tmpCategory,_tmpType,_tmpSellingPrice,_tmpManualCost,_tmpLowStockLevel,_tmpShop1TargetQty,_tmpShop2TargetQty,_tmpIsActive,_tmpUpdatedAt,_tmpIsSynced,_tmpIsDeleted);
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
