// Only file controls may read a path from the device. Treat path-like text in
// a field such as a remark or the station's equipment list as ordinary text.
const images = new Set([
  'samplePhoto',
  'photo',
  'attachmentUrls',
  'mediaSequence',
  'remarkMedia',
  'photoFile',
  'imageUrl'
]);

export function mediaKind(field: string) {
  if (images.has(field)) return 'image';
  if (field === 'recordingUrl') return 'attachment';
}
