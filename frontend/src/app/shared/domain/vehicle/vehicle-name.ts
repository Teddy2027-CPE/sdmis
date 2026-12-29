import { Vehicle } from './vehicle.dto';

export function formatVehicleName({
  typeCode,
  radioId,
}: Pick<Vehicle, 'typeCode' | 'radioId'>): string {
  return `${typeCode} ${radioId}`;
}
