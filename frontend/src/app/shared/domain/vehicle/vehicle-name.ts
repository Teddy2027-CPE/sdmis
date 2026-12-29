import { Vehicle } from './vehicle.dto';

export function formatVehicleName({ typeCode, radioId }: Vehicle): string {
  return `${typeCode} ${radioId}`;
}
