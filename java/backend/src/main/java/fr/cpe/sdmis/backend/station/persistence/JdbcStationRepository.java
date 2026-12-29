package fr.cpe.sdmis.backend.station.persistence;

import fr.cpe.sdmis.backend.station.model.Station;
import fr.cpe.sdmis.backend.station.repository.StationRepository;
import fr.cpe.sdmis.common.frame.Coordinates;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcStationRepository implements StationRepository {

    private final JdbcClient jdbcClient;

    JdbcStationRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<Station> findAllActive() {
        return jdbcClient
                .sql("""
                        SELECT id, name, address, ST_Y(position::geometry) AS lat, ST_X(position::geometry) AS lon
                          FROM station
                         WHERE active
                         ORDER BY name
                        """)
                .query((resultSet, rowNumber) -> new Station(
                        resultSet.getLong("id"),
                        resultSet.getString("name"),
                        resultSet.getString("address"),
                        new Coordinates(resultSet.getDouble("lat"), resultSet.getDouble("lon"))))
                .list();
    }
}
