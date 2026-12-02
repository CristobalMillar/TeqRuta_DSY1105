package com.example.teqruta.data.local;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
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
public final class ViajeDao_Impl implements ViajeDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<ViajeEntity> __insertionAdapterOfViajeEntity;

  public ViajeDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfViajeEntity = new EntityInsertionAdapter<ViajeEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `viajes` (`id`,`fecha`,`odometro`,`latitud`,`longitud`,`fotoRuta`) VALUES (nullif(?, 0),?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ViajeEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getFecha());
        statement.bindDouble(3, entity.getOdometro());
        statement.bindDouble(4, entity.getLatitud());
        statement.bindDouble(5, entity.getLongitud());
        statement.bindString(6, entity.getFotoRuta());
      }
    };
  }

  @Override
  public Object insertarViaje(final ViajeEntity viaje,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfViajeEntity.insert(viaje);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<ViajeEntity>> obtenerTodosLosViajes() {
    final String _sql = "SELECT * FROM viajes ORDER BY id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"viajes"}, new Callable<List<ViajeEntity>>() {
      @Override
      @NonNull
      public List<ViajeEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfFecha = CursorUtil.getColumnIndexOrThrow(_cursor, "fecha");
          final int _cursorIndexOfOdometro = CursorUtil.getColumnIndexOrThrow(_cursor, "odometro");
          final int _cursorIndexOfLatitud = CursorUtil.getColumnIndexOrThrow(_cursor, "latitud");
          final int _cursorIndexOfLongitud = CursorUtil.getColumnIndexOrThrow(_cursor, "longitud");
          final int _cursorIndexOfFotoRuta = CursorUtil.getColumnIndexOrThrow(_cursor, "fotoRuta");
          final List<ViajeEntity> _result = new ArrayList<ViajeEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ViajeEntity _item;
            final int _tmpId;
            _tmpId = _cursor.getInt(_cursorIndexOfId);
            final String _tmpFecha;
            _tmpFecha = _cursor.getString(_cursorIndexOfFecha);
            final double _tmpOdometro;
            _tmpOdometro = _cursor.getDouble(_cursorIndexOfOdometro);
            final double _tmpLatitud;
            _tmpLatitud = _cursor.getDouble(_cursorIndexOfLatitud);
            final double _tmpLongitud;
            _tmpLongitud = _cursor.getDouble(_cursorIndexOfLongitud);
            final String _tmpFotoRuta;
            _tmpFotoRuta = _cursor.getString(_cursorIndexOfFotoRuta);
            _item = new ViajeEntity(_tmpId,_tmpFecha,_tmpOdometro,_tmpLatitud,_tmpLongitud,_tmpFotoRuta);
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
