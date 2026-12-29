import type { SupportedLanguage } from '../../../core/language/supported-languages';
import type { RequiredVehicles } from './incident.dto';

const nonBreakingSpace = '\u00a0';
const namedVehicleTypes = new Set(['FPT', 'EPA', 'VSAV', 'VSR', 'CCF', 'VTU']);

export function describeRequiredVehicles(
  requiredVehicles: readonly Pick<RequiredVehicles, 'vehicleTypeCode' | 'quantity'>[],
  language: SupportedLanguage,
  translate: (key: string) => string,
): string {
  const descriptions = requiredVehicles.map(({ vehicleTypeCode, quantity }) => {
    const name = namedVehicleTypes.has(vehicleTypeCode)
      ? translate(`vehicleType.${vehicleTypeCode}.${quantity === 1 ? 'one' : 'other'}`)
      : vehicleTypeCode;
    return `${quantity}${nonBreakingSpace}${name}`;
  });
  return new Intl.ListFormat(language, { type: 'conjunction' }).format(descriptions);
}
