import type { CapacitorConfig } from '@capacitor/cli';
const config: CapacitorConfig = {
  appId: 'com.phantom.questpatcher',
  appName: 'Phantom Patcher',
  webDir: 'dist/client',
  android: { allowMixedContent: false }
};
export default config;
