package fr.cpe.sdmis.backend.station.model;

import fr.cpe.sdmis.common.frame.Coordinates;

public record Station(long id, String name, String address, Coordinates position) {}
