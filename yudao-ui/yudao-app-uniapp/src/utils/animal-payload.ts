/** Match the existing Java request contracts for online saves and older offline queues. */
export function normalizeAnimalPayload(animal: string, value: any): any {
  const payload = JSON.parse(JSON.stringify(value));
  const lists: Record<string, string[]> = {
    bird: ['surveyDetails', 'measurements', 'cameraTrapRecords', 'voiceprintRecords'],
    mammal: ['monitorRecordSpeciess', 'mammalCameraTraps'],
    fish: ['obsAdultCatchAs', 'obsEarlyResourceBs', 'obsSonarCs', 'obsMarkRecapDs'],
    amphibian: ['obsGeneralAs', 'obsMarkRecapBs', 'cameraTrapCs'],
    reptile: ['obsGeneralAs', 'obsRecaptureBs', 'cameraTrapCs']
  };
  for (const key of lists[animal] || []) if (payload[key] == null) payload[key] = [];
  const walk = (target: any) => {
    if (!target || typeof target !== 'object') return;
    for (const key of Object.keys(target)) {
      if (key.startsWith('_recording_')) {
        delete target[key];
        continue;
      }
      const value = target[key];
      if (value && typeof value === 'object') { walk(value); continue; }
      if (typeof value !== 'string') continue;
      if (key === 'isRecapture' && ['是', '否'].includes(value)) target[key] = value === '是';
      // A date-only picker in older versions intentionally represents midnight, not the current time.
      if (['shootTime', 'releaseTime', ...(animal === 'fish' ? ['captureTime'] : [])].includes(key)) {
        if (/^\d{4}-\d{2}-\d{2}$/.test(value)) target[key] = value + ' 00:00:00';
        else if (/^\d{4}-\d{2}-\d{2}T/.test(value)) target[key] = value.replace('T', ' ');
      }
      if (/^\d{2}:\d{2}$/.test(value) && /Time$|^timeStart$|^timePoint$/.test(key)) target[key] = value + ':00';
    }
  };
  walk(payload);
  return payload;
}
