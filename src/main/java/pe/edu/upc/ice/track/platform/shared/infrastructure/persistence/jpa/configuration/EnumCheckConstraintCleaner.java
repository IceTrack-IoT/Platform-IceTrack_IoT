package pe.edu.upc.ice.track.platform.shared.infrastructure.persistence.jpa.configuration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Drops the check constraints Hibernate generates for enum columns on PostgreSQL.
 *
 * <p>When Hibernate creates a table it restricts every {@code @Enumerated(EnumType.STRING)} column
 * to the constants the enum had at that moment, but {@code ddl-auto=update} never rewrites that
 * constraint afterwards. A constant added later, such as a new role or a new edge event type, is
 * then refused by the database although the code accepts it. The domain already validates these
 * values, so the generated constraints are removed on every start, before any startup handler
 * writes to the database. The checks written by hand with {@code @Check} have no array of
 * constants and are kept.</p>
 *
 * <p>It does nothing on any database other than PostgreSQL.</p>
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class EnumCheckConstraintCleaner implements ApplicationRunner {

  private static final String ENUM_CHECKS = """
      SELECT rel.relname, con.conname
        FROM pg_constraint con
        JOIN pg_class rel ON rel.oid = con.conrelid
        JOIN pg_namespace nsp ON nsp.oid = rel.relnamespace
       WHERE con.contype = 'c'
         AND nsp.nspname = current_schema()
         AND pg_get_constraintdef(con.oid) LIKE '%= ANY ((ARRAY[%::character varying%'
      """;

  private final DataSource dataSource;

  public EnumCheckConstraintCleaner(DataSource dataSource) {
    this.dataSource = dataSource;
  }

  @Override
  public void run(ApplicationArguments args) throws SQLException {
    try (Connection connection = dataSource.getConnection()) {
      if (!"PostgreSQL".equals(connection.getMetaData().getDatabaseProductName())) {
        return;
      }
      List<String[]> constraints = new ArrayList<>();
      try (Statement statement = connection.createStatement();
           ResultSet rows = statement.executeQuery(ENUM_CHECKS)) {
        while (rows.next()) {
          constraints.add(new String[] {rows.getString(1), rows.getString(2)});
        }
      }
      try (Statement statement = connection.createStatement()) {
        for (String[] constraint : constraints) {
          statement.execute("ALTER TABLE " + quote(constraint[0])
              + " DROP CONSTRAINT IF EXISTS " + quote(constraint[1]));
          log.info("Dropped enum check constraint {} on table {}", constraint[1], constraint[0]);
        }
      }
    }
  }

  private static String quote(String identifier) {
    return '"' + identifier.replace("\"", "\"\"") + '"';
  }
}
