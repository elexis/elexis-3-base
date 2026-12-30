package ch.elexis.base.ch.arzttarife.model.importer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.rgw.tools.IJdbcLink;

/**
 * Minimal plain-JDBC replacement for the legacy ch.rgw.tools.JdbcLink, used as
 * in-memory H2 staging database by the arzttarife reference data importers.
 * Implements {@link IJdbcLink} so instances can be passed to
 * AccessWrapper.convertTable. A single connection is kept open for the whole
 * import; a named H2 in-memory database persists as long as one connection to
 * it is open.
 */
public class ImportCacheDb implements IJdbcLink, AutoCloseable {

	private static final Logger logger = LoggerFactory.getLogger(ImportCacheDb.class);

	private final Connection connection;

	public ImportCacheDb(String name) throws SQLException {
		try {
			Class.forName("org.h2.Driver");
		} catch (ClassNotFoundException e) {
			throw new SQLException("H2 JDBC driver not found", e);
		}
		connection = DriverManager.getConnection("jdbc:h2:mem:" + name, "", "");
	}

	public Statement createStatement() throws SQLException {
		return connection.createStatement();
	}

	@Override
	public int exec(String sql) {
		try (Statement stm = connection.createStatement()) {
			stm.execute(sql);
			return stm.getUpdateCount();
		} catch (SQLException e) {
			throw new IllegalStateException("Error executing statement: " + sql, e);
		}
	}

	@Override
	public PreparedStatement prepareStatement(String sql) {
		try {
			return connection.prepareStatement(sql);
		} catch (SQLException e) {
			throw new IllegalStateException("Error preparing statement: " + sql, e);
		}
	}

	@Override
	public void close() {
		try {
			connection.close();
		} catch (SQLException e) {
			logger.warn("Error closing cache database", e);
		}
	}
}
