package com.discpedia.config;

import java.sql.Connection;
import java.sql.SQLException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class PriceAlertNotificationIndex implements ApplicationRunner {

	private final JdbcTemplate jdbc;

	@Override
	public void run(ApplicationArguments arguments) {
		jdbc.execute((ConnectionCallback<Void>) connection -> {
			migrate(connection);
			return null;
		});
	}

	static void migrate(Connection connection) throws SQLException {
		var metadata = connection.getMetaData();
		if (!"MySQL".equals(metadata.getDatabaseProductName())) {
			return;
		}
		boolean legacyIndex = false;
		boolean replacementIndex = false;
		try (var indexes = metadata.getIndexInfo(connection.getCatalog(), null, "album_notifications", true, false)) {
			while (indexes.next()) {
				String name = indexes.getString("INDEX_NAME");
				legacyIndex |= "uk_notifications_user_type_album".equalsIgnoreCase(name);
				replacementIndex |= "uk_notifications_album_event".equalsIgnoreCase(name);
			}
		}
		if (!legacyIndex) {
			return;
		}
		if (!replacementIndex) {
			throw new IllegalStateException("The replacement album notification index must exist before removing the old index");
		}
		try (var statement = connection.createStatement()) {
			statement.executeUpdate("ALTER TABLE album_notifications DROP INDEX uk_notifications_user_type_album");
		}
	}
}
