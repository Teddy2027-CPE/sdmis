GRANT USAGE ON SCHEMA public TO sdmis_decision;

GRANT SELECT ON station, vehicle_type, incident_type, required_resource, vehicle, vehicle_radio_state, firefighter, incident
  TO sdmis_decision;

GRANT UPDATE (status, processed_severity, version) ON incident TO sdmis_decision;
