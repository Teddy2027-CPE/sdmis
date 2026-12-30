-- Casernes de la Métropole de Lyon publiées par le SDMIS (data.grandlyon.com, Licence Ouverte, données du 07/09/2023).
-- Les véhicules sont inventés.
UPDATE station
   SET name = renamed_station.new_name
  FROM (VALUES
    ('Lyon Part-Dieu', 'Lyon-Corneille'),
    ('Lyon Gerland', 'Lyon-Gerland'),
    ('Lyon Croix-Rousse', 'Lyon-Croix-Rousse'),
    ('Lyon Duchère', 'Lyon-Duchère'),
    ('Villeurbanne Cusset', 'Villeurbanne-Cusset')
  ) AS renamed_station (old_name, new_name)
 WHERE station.name = renamed_station.old_name;

INSERT INTO station (name, address, position)
SELECT demo_station.name, demo_station.address, ST_SetSRID(ST_MakePoint(demo_station.lon, demo_station.lat), 4326)
  FROM (VALUES
    ('Collonges-au-Mont-d''Or', '37 rue Pierre Pays, 69660 Collonges-au-Mont-d''Or', 45.81727, 4.84733),
    ('Couzon-au-Mont-d''Or', '2 rue Aristide Briand, 69270 Couzon-au-Mont-d''Or', 45.84556, 4.83006),
    ('Ecully', '1 avenue du Hêtre Pourpre, 69130 Ecully', 45.77271, 4.77822),
    ('Feyzin', 'Rue Champ Perrier, lieu-dit La Radio, 69320 Feyzin', 45.68337, 4.86179),
    ('Fontaines-sur-Saône', '182 chemin Roy, 69270 Fontaines-sur-Saône', 45.82959, 4.85603),
    ('Genay / Neuville-sur-Saône', 'Passage Claudius Barret, 69730 Genay', 45.89614, 4.81987),
    ('Givors', 'Avenue du Prof. Fleming, 69700 Givors', 45.60040, 4.76694),
    ('Jonage', '44 rue de la République, 69330 Jonage', 45.79040, 5.04291),
    ('La-Tour-de-Salvagny / Dommartin', '66 avenue de la Poterie, 69890 La-Tour-de-Salvagny', 45.82485, 4.71550),
    ('Lissieu', 'Lieu-dit Favière, 69380 Lissieu', 45.87085, 4.74869),
    ('Lyon-Confluence', '10 rue Smith, 69002 Lyon', 45.74654, 4.82521),
    ('Lyon-Corneille', '78 rue Pierre Corneille, 69003 Lyon', 45.76272, 4.84360),
    ('Lyon-Croix-Rousse', '120 rue Philippe de Lasalle, 69004 Lyon', 45.78404, 4.82105),
    ('Lyon-Duchère', '357 avenue de Champagne, 69009 Lyon', 45.79057, 4.79772),
    ('Lyon-Gerland', '17-19 avenue Debourg, 69007 Lyon', 45.73183, 4.82850),
    ('Lyon-Rochat', '3 rue de la Madeleine, 69007 Lyon', 45.74993, 4.84815),
    ('Marcy-l''Etoile / Charbonnières-les-Bains', '1543 route de Sain Bel, 69280 Marcy-l''Etoile', 45.78695, 4.71336),
    ('Meyzieu / Décines', '10 boulevard Ambroise Paré, 69330 Meyzieu', 45.77010, 4.98859),
    ('Mions', 'Rue Mangetemps, 69780 Mions', 45.67026, 4.94023),
    ('Pierre-Bénite', '96 boulevard de l''Europe, 69310 Oullins-Pierre-Bénite', 45.70024, 4.82216),
    ('Poleymieux-au-Mont-d''Or', '278 chemin de la Perronnière, 69250 Poleymieux-au-Mont-d''Or', 45.86031, 4.80175),
    ('Quincieux', '2 chemin de la Bottière, 69650 Quincieux', 45.91652, 4.77268),
    ('Rillieux-la-Pape', '194 avenue Victor Hugo, 69140 Rillieux-la-Pape', 45.81979, 4.89163),
    ('Saint-Cyr-au-Mont-d''Or / Saint-Didier-au-Mont-d''Or', '1 chemin de la sapeuraille, 69450 Saint-Cyr-au-Mont-d''Or', 45.80378, 4.82217),
    ('Saint-Priest', '94 rue du Dauphiné, 69800 Saint-Priest', 45.71622, 4.91279),
    ('Sainte-Foy-lès-Lyon / Francheville', '21 rue Sainte Barbe, 69110 Sainte-Foy-lès-Lyon', 45.73275, 4.78738),
    ('Tassin-la-Demi-Lune', '36 avenue Général Brosset, 69160 Tassin-la-Demi-Lune', 45.75660, 4.78054),
    ('Vernaison / Charly', '213 chemin des Rivières, 69390 Vernaison', 45.65006, 4.80184),
    ('Villeurbanne-Cusset', '11 rue Baudin, 69100 Villeurbanne', 45.76545, 4.90515),
    ('Villeurbanne-La-Doua', '35 rue Georges Courteline, 69100 Villeurbanne', 45.77881, 4.87835)
  ) AS demo_station (name, address, lat, lon)
ON CONFLICT (name) DO UPDATE SET address = EXCLUDED.address, position = EXCLUDED.position;

INSERT INTO vehicle (radio_id, license_plate, vehicle_type_id, station_id, simulated)
SELECT demo_vehicle.radio_id, demo_vehicle.license_plate, vehicle_type.id, station.id, true
  FROM (VALUES
    (1, 'DEMO-01', 'FPT', 'Lyon-Corneille'),
    (2, 'DEMO-02', 'VSAV', 'Lyon-Corneille'),
    (3, 'DEMO-03', 'EPA', 'Lyon-Corneille'),
    (4, 'DEMO-04', 'FPT', 'Lyon-Gerland'),
    (5, 'DEMO-05', 'VSAV', 'Lyon-Gerland'),
    (6, 'DEMO-06', 'VTU', 'Lyon-Gerland'),
    (7, 'DEMO-07', 'VSAV', 'Lyon-Croix-Rousse'),
    (8, 'DEMO-08', 'CCF', 'Lyon-Croix-Rousse'),
    (9, 'DEMO-09', 'CCF', 'Lyon-Duchère'),
    (10, 'DEMO-10', 'CCF', 'Lyon-Duchère'),
    (11, 'DEMO-11', 'FPT', 'Villeurbanne-Cusset'),
    (12, 'DEMO-12', 'VSAV', 'Villeurbanne-Cusset'),
    (13, 'DEMO-13', 'VSR', 'Villeurbanne-Cusset'),
    (14, 'DEMO-14', 'VTU', 'Villeurbanne-La-Doua'),
    (15, 'DEMO-15', 'VSAV', 'Collonges-au-Mont-d''Or'),
    (16, 'DEMO-16', 'CCF', 'Collonges-au-Mont-d''Or'),
    (17, 'DEMO-17', 'VSAV', 'Couzon-au-Mont-d''Or'),
    (18, 'DEMO-18', 'CCF', 'Couzon-au-Mont-d''Or'),
    (19, 'DEMO-19', 'FPT', 'Ecully'),
    (20, 'DEMO-20', 'VSAV', 'Ecully'),
    (21, 'DEMO-21', 'FPT', 'Feyzin'),
    (22, 'DEMO-22', 'VSAV', 'Feyzin'),
    (23, 'DEMO-23', 'FPT', 'Fontaines-sur-Saône'),
    (24, 'DEMO-24', 'VSAV', 'Fontaines-sur-Saône'),
    (25, 'DEMO-25', 'FPT', 'Genay / Neuville-sur-Saône'),
    (26, 'DEMO-26', 'VSAV', 'Genay / Neuville-sur-Saône'),
    (27, 'DEMO-27', 'FPT', 'Givors'),
    (28, 'DEMO-28', 'VSAV', 'Givors'),
    (29, 'DEMO-29', 'VSR', 'Givors'),
    (30, 'DEMO-30', 'VSAV', 'Jonage'),
    (31, 'DEMO-31', 'CCF', 'Jonage'),
    (32, 'DEMO-32', 'VSAV', 'La-Tour-de-Salvagny / Dommartin'),
    (33, 'DEMO-33', 'CCF', 'La-Tour-de-Salvagny / Dommartin'),
    (34, 'DEMO-34', 'VSAV', 'Lissieu'),
    (35, 'DEMO-35', 'CCF', 'Lissieu'),
    (36, 'DEMO-36', 'VSAV', 'Lyon-Confluence'),
    (37, 'DEMO-37', 'VTU', 'Lyon-Confluence'),
    (38, 'DEMO-38', 'FPT', 'Lyon-Croix-Rousse'),
    (39, 'DEMO-39', 'FPT', 'Lyon-Duchère'),
    (40, 'DEMO-40', 'FPT', 'Lyon-Rochat'),
    (41, 'DEMO-41', 'VSAV', 'Lyon-Rochat'),
    (42, 'DEMO-42', 'EPA', 'Lyon-Rochat'),
    (43, 'DEMO-43', 'VSAV', 'Marcy-l''Etoile / Charbonnières-les-Bains'),
    (44, 'DEMO-44', 'CCF', 'Marcy-l''Etoile / Charbonnières-les-Bains'),
    (45, 'DEMO-45', 'FPT', 'Meyzieu / Décines'),
    (46, 'DEMO-46', 'VSAV', 'Meyzieu / Décines'),
    (47, 'DEMO-47', 'EPA', 'Meyzieu / Décines'),
    (48, 'DEMO-48', 'VSAV', 'Mions'),
    (49, 'DEMO-49', 'CCF', 'Mions'),
    (50, 'DEMO-50', 'FPT', 'Pierre-Bénite'),
    (51, 'DEMO-51', 'VSAV', 'Pierre-Bénite'),
    (52, 'DEMO-52', 'VSAV', 'Poleymieux-au-Mont-d''Or'),
    (53, 'DEMO-53', 'CCF', 'Poleymieux-au-Mont-d''Or'),
    (54, 'DEMO-54', 'VSAV', 'Quincieux'),
    (55, 'DEMO-55', 'CCF', 'Quincieux'),
    (56, 'DEMO-56', 'FPT', 'Rillieux-la-Pape'),
    (57, 'DEMO-57', 'VSAV', 'Rillieux-la-Pape'),
    (58, 'DEMO-58', 'VSAV', 'Saint-Cyr-au-Mont-d''Or / Saint-Didier-au-Mont-d''Or'),
    (59, 'DEMO-59', 'CCF', 'Saint-Cyr-au-Mont-d''Or / Saint-Didier-au-Mont-d''Or'),
    (60, 'DEMO-60', 'FPT', 'Saint-Priest'),
    (61, 'DEMO-61', 'VSAV', 'Saint-Priest'),
    (62, 'DEMO-62', 'VSR', 'Saint-Priest'),
    (63, 'DEMO-63', 'FPT', 'Sainte-Foy-lès-Lyon / Francheville'),
    (64, 'DEMO-64', 'VSAV', 'Sainte-Foy-lès-Lyon / Francheville'),
    (65, 'DEMO-65', 'FPT', 'Tassin-la-Demi-Lune'),
    (66, 'DEMO-66', 'VSAV', 'Tassin-la-Demi-Lune'),
    (67, 'DEMO-67', 'VSAV', 'Vernaison / Charly'),
    (68, 'DEMO-68', 'CCF', 'Vernaison / Charly'),
    (69, 'DEMO-69', 'FPT', 'Villeurbanne-La-Doua'),
    (70, 'DEMO-70', 'VSAV', 'Villeurbanne-La-Doua')
  ) AS demo_vehicle (radio_id, license_plate, vehicle_type_code, station_name)
  JOIN vehicle_type ON vehicle_type.code = demo_vehicle.vehicle_type_code
  JOIN station ON station.name = demo_vehicle.station_name
ON CONFLICT (radio_id) DO UPDATE SET station_id = EXCLUDED.station_id
 WHERE vehicle.license_plate = EXCLUDED.license_plate;

INSERT INTO vehicle_radio_state (vehicle_id)
SELECT id FROM vehicle
ON CONFLICT DO NOTHING;
