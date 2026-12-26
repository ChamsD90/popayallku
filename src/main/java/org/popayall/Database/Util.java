package org.popayall.Database;

import java.lang.invoke.MethodType;
import java.lang.reflect.RecordComponent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class Util {

  @Inject
  DataSource dataSource;

  // Connection: tutup dengan try-with-resources supaya kembali ke pool
  public Connection getConnection() throws SQLException {
    return dataSource.getConnection();
  }

  // Jalankan SELECT, hasilnya langsung jadi List model (record)
  public <T extends Record> List<T> query(Class<T> model, String sql, Object... params) {
    try (Connection conn = getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {

      for (int i = 0; i < params.length; i++) {
        ps.setObject(i + 1, params[i]);
      }

      try (ResultSet rs = ps.executeQuery()) {
        List<T> result = new ArrayList<>();
        while (rs.next()) {
          result.add(extract(rs, model));
        }
        return result;
      }
    } catch (SQLException e) {
      throw new IllegalStateException("Query gagal", e);
    }
  }

  // Model extract: field createdAt dibaca dari kolom created_at
  private <T extends Record> T extract(ResultSet rs, Class<T> model) throws SQLException {
    RecordComponent[] fields = model.getRecordComponents();
    Class<?>[] types = new Class<?>[fields.length];
    Object[] values = new Object[fields.length];

    for (int i = 0; i < fields.length; i++) {
      types[i] = fields[i].getType();
      String column = fields[i].getName()
          .replaceAll("([a-z0-9])([A-Z])", "$1_$2")
          .toLowerCase();
      Class<?> boxed = MethodType.methodType(types[i]).wrap().returnType();
      values[i] = rs.getObject(column, boxed);
    }

    try {
      var constructor = model.getDeclaredConstructor(types);
      constructor.setAccessible(true);
      return constructor.newInstance(values);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("Gagal membuat " + model.getSimpleName(), e);
    }
  }
}