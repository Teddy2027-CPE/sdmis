const controlRoomPath = '/ws/control-room';

export function toControlRoomAddress(apiUrl: string): string {
  const address = new URL(controlRoomPath, apiUrl);
  address.protocol = address.protocol === 'https:' ? 'wss:' : 'ws:';
  return address.href;
}
