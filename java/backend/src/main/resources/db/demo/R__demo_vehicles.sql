INSERT INTO station (name, address, position)
SELECT demo_station.name, demo_station.address, ST_SetSRID(ST_MakePoint(demo_station.lon, demo_station.lat), 4326)
  FROM (VALUES
    ('Lyon Part-Dieu', 'Lyon 3e', 45.7600, 4.8560),
    ('Lyon Gerland', 'Lyon 7e', 45.7300, 4.8330),
    ('Lyon Croix-Rousse', 'Lyon 4e', 45.7770, 4.8280),
    ('Lyon Duchère', 'Lyon 9e', 45.7880, 4.7990),
    ('Villeurbanne Cusset', 'Villeurbanne', 45.7660, 4.9000)
  ) AS demo_station (name, address, lat, lon)
ON CONFLICT DO NOTHING;

INSERT INTO vehicle (radio_id, license_plate, vehicle_type_id, station_id, simulated)
SELECT demo_vehicle.radio_id, demo_vehicle.license_plate, vehicle_type.id, station.id, true
  FROM (VALUES
    (1, 'DEMO-01', 'FPT', 'Lyon Part-Dieu'),
    (2, 'DEMO-02', 'VSAV', 'Lyon Part-Dieu'),
    (3, 'DEMO-03', 'EPA', 'Lyon Part-Dieu'),
    (4, 'DEMO-04', 'FPT', 'Lyon Gerland'),
    (5, 'DEMO-05', 'VSAV', 'Lyon Gerland'),
    (6, 'DEMO-06', 'VTU', 'Lyon Gerland'),
    (7, 'DEMO-07', 'VSAV', 'Lyon Croix-Rousse'),
    (8, 'DEMO-08', 'CCF', 'Lyon Croix-Rousse'),
    (9, 'DEMO-09', 'CCF', 'Lyon Duchère'),
    (10, 'DEMO-10', 'CCF', 'Lyon Duchère'),
    (11, 'DEMO-11', 'FPT', 'Villeurbanne Cusset'),
    (12, 'DEMO-12', 'VSAV', 'Villeurbanne Cusset'),
    (13, 'DEMO-13', 'VSR', 'Villeurbanne Cusset'),
    (14, 'DEMO-14', 'VTU', 'Villeurbanne Cusset')
  ) AS demo_vehicle (radio_id, license_plate, vehicle_type_code, station_name)
  JOIN vehicle_type ON vehicle_type.code = demo_vehicle.vehicle_type_code
  JOIN station ON station.name = demo_vehicle.station_name
ON CONFLICT DO NOTHING;

INSERT INTO vehicle_radio_state (vehicle_id)
SELECT id FROM vehicle
ON CONFLICT DO NOTHING;
